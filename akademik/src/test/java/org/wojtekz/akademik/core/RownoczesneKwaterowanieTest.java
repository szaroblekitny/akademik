package org.wojtekz.akademik.core;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;

/**
 * Kwaterowanie i opróżnianie, gdy w tym samym czasie ktoś inny zmienia pokój albo studenta.
 * Jedna ze zmian musi się wtedy nie udać z wyjątkiem {@link ConcurrencyFailureException},
 * a nie nadpisać po cichu drugą.
 * <p>
 * Równoczesną pracę dwóch osób udają dwie transakcje JTA w jednym wątku, więc kolejność
 * zdarzeń jest zawsze ta sama (metoda {@link #zeZmianaWTrakcie}):
 * <ol>
 * <li>transakcja kierownika wczytuje pokoje i studentów;</li>
 * <li>Atomikos ją zawiesza, a druga transakcja zmienia dane i się zatwierdza;</li>
 * <li>transakcja kierownika wraca i pracuje dalej na danych wczytanych w punkcie 1.</li>
 * </ol>
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
// metody zmieniające dane wolno wołać tylko kierownikowi
@WithMockUser(roles = "KIEROWNIK")
class RownoczesneKwaterowanieTest {

	private Akademik akademik;
	private StudentRepository studentRepo;
	private PokojRepository pokojRepo;
	private TransactionTemplate transakcjaKierownika;
	private TransactionTemplate osobnaTransakcja;

	@Autowired
	void setAkademik(Akademik akademik) {
		this.akademik = akademik;
	}

	@Autowired
	void setStudentRepo(StudentRepository studentRepo) {
		this.studentRepo = studentRepo;
	}

	@Autowired
	void setPokojRepo(PokojRepository pokojRepo) {
		this.pokojRepo = pokojRepo;
	}

	@Autowired
	void setMenedzerTransakcji(PlatformTransactionManager menedzerTransakcji) {
		transakcjaKierownika = new TransactionTemplate(menedzerTransakcji);
		osobnaTransakcja = new TransactionTemplate(menedzerTransakcji);
		osobnaTransakcja.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
	}

	/** Jeden pokój z 4 miejscami i czterech mężczyzn, jeszcze bez pokoju. */
	@BeforeEach
	void zapiszDane() {
		wyczyscBaze();
		Pokoj pokoj = new Pokoj();
		pokoj.setNumerPokoju("101");
		pokoj.setLiczbaMiejsc(4);
		pokojRepo.save(pokoj);
		for (String imie : List.of("Adam", "Bartek", "Czesław", "Daniel")) {
			Student student = new Student();
			student.setImie(imie);
			student.setNazwisko("Testowy");
			student.setPlec(Plec.MEZCZYZNA);
			studentRepo.save(student);
		}
	}

	@AfterEach
	void wyczyscBaze() {
		studentRepo.deleteAll();
		pokojRepo.deleteAll();
	}

	/**
	 * Ktoś zmniejsza pokój z 4 miejsc do 1, gdy kwaterowanie ma go już wczytanego. Bez wykrycia
	 * tej zmiany do pokoju z jednym miejscem trafiłyby 4 osoby.
	 */
	@Test
	void testZmniejszeniaPokojuWTrakcieKwaterowania() {
		zeZmianaWTrakcie(this::zmniejszPokoj,
				() -> akademik.zakwaterujOdNowa());

		Assertions.assertAll(
				() -> Assertions.assertEquals(1, jedynyPokoj().getLiczbaMiejsc(), "----> zmiana pokoju została"),
				() -> Assertions.assertEquals(0, zakwaterowanych(), "----> kwaterunek się nie zapisał"));
	}

	/** Ktoś poprawia nazwisko w trakcie kwaterowania: poprawka zostaje, kwaterunek się nie zapisuje. */
	@Test
	void testZmianyStudentaWTrakcieKwaterowania() {
		zeZmianaWTrakcie(this::poprawNazwiskoAdama, () -> akademik.zakwaterujOdNowa());

		Assertions.assertAll(
				() -> Assertions.assertEquals("Poprawiony", adam().getNazwisko(), "----> poprawka została"),
				() -> Assertions.assertEquals(0, zakwaterowanych(), "----> kwaterunek się nie zapisał"));
	}

	/** Ktoś poprawia nazwisko w trakcie opróżniania: poprawka zostaje i wszyscy zostają w pokoju. */
	@Test
	void testZmianyStudentaWTrakcieOprozniania() {
		akademik.zakwaterujOdNowa();

		zeZmianaWTrakcie(this::poprawNazwiskoAdama, () -> akademik.oproznij());

		Assertions.assertAll(
				() -> Assertions.assertEquals("Poprawiony", adam().getNazwisko(), "----> poprawka została"),
				() -> Assertions.assertEquals(4, zakwaterowanych(), "----> opróżnienie się nie zapisało"));
	}

	/**
	 * Odwrotna kolejność: ktoś wczytał pusty pokój, potem kierownik zakwaterował w nim 4 osoby,
	 * a dopiero teraz zapisuje się zmniejszenie do 1 miejsca. Kwaterowanie nie zmienia danych
	 * pokoju, ale musi podnieść jego wersję, żeby ten zapis się nie udał.
	 */
	@Test
	void testZapisuPokojuWczytanegoPrzedKwaterowaniem() {
		Pokoj wczytanyWczesniej = jedynyPokoj();
		akademik.zakwaterujOdNowa();

		wczytanyWczesniej.setLiczbaMiejsc(1);

		Assertions.assertThrows(ConcurrencyFailureException.class, () -> pokojRepo.saveAndFlush(wczytanyWczesniej));
		Assertions.assertEquals(4, jedynyPokoj().getLiczbaMiejsc(), "----> liczba miejsc bez zmian");
	}

	/**
	 * Wykonuje pracę kierownika na danych, które ktoś zmienił po ich wczytaniu, i sprawdza,
	 * że konflikt zgłasza już sama metoda klasy {@link Akademik}, a nie zatwierdzanie transakcji.
	 *
	 * @param cudzaZmiana zmiana danych, zatwierdzana w osobnej transakcji
	 * @param pracaKierownika kwaterowanie albo opróżnianie
	 */
	private void zeZmianaWTrakcie(Runnable cudzaZmiana, Executable pracaKierownika) {
		transakcjaKierownika.executeWithoutResult(stan -> {
			pokojRepo.findAll();
			studentRepo.findAll();
			osobnaTransakcja.executeWithoutResult(osobna -> cudzaZmiana.run());

			Assertions.assertThrows(ConcurrencyFailureException.class, pracaKierownika);
			// po konflikcie transakcji nie da się zatwierdzić
			stan.setRollbackOnly();
		});
	}

	private void zmniejszPokoj() {
		Pokoj pokoj = jedynyPokoj();
		pokoj.setLiczbaMiejsc(1);
		pokojRepo.save(pokoj);
	}

	private void poprawNazwiskoAdama() {
		Student student = adam();
		student.setNazwisko("Poprawiony");
		studentRepo.save(student);
	}

	private Pokoj jedynyPokoj() {
		return pokojRepo.findByNumerPokoju("101").getFirst();
	}

	private Student adam() {
		return studentRepo.findAll().stream()
				.filter(student -> "Adam".equals(student.getImie())).findFirst().orElseThrow();
	}

	private long zakwaterowanych() {
		return studentRepo.wszyscyZPokojami().stream().filter(student -> student.getPokoj() != null).count();
	}
}
