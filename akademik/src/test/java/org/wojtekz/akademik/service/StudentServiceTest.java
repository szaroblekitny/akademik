package org.wojtekz.akademik.service;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;

/**
 * Testy reguł dodawania, zmiany i usuwania studentów na bazie testowej. Każdy test sprawdza
 * wynik usługi i stan w bazie, bo przy błędzie w danych baza ma zostać nietknięta.
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
// metody zmieniające dane wolno wołać tylko kierownikowi
@WithMockUser(roles = "KIEROWNIK")
class StudentServiceTest {

	@Autowired
	private StudentService studentService;

	@Autowired
	private StudentRepository studentRepo;

	@Autowired
	private PokojRepository pokojRepo;

	@BeforeEach
	@AfterEach
	void wyczyscBaze() {
		studentRepo.deleteAll();
		pokojRepo.deleteAll();
	}

	/** Nowy student: zapisany z ID z sekwencji, imię i nazwisko bez spacji na brzegach. */
	@Test
	void testDodaniaStudenta() {
		WynikZapisu<Student> wynik = studentService.dodaj(" Jan ", " Kowal ", Plec.MEZCZYZNA);

		Assertions.assertEquals(List.of(), wynik.bledy());
		Student zBazy = studentRepo.findById(wynik.obiekt().getId()).orElseThrow();
		Assertions.assertEquals("Jan", zBazy.getImie());
		Assertions.assertEquals("Kowal", zBazy.getNazwisko());
	}

	/** Kilka spacji w środku imienia i nazwiska zmienia się w jedną, przy dodaniu i przy zmianie. */
	@Test
	void testSpacjiWSrodku() {
		Student nowy = studentService.dodaj("Anna   Maria", "Nowak  -  Kowal", Plec.KOBIETA).obiekt();
		Assertions.assertEquals("Anna Maria", nowy.getImie());
		Assertions.assertEquals("Nowak - Kowal", nowy.getNazwisko());

		nowy.setImie("Anna  Ewa");
		Assertions.assertEquals("Anna Ewa", studentService.zmien(nowy).obiekt().getImie());
	}

	/** Bez płci kwaterowanie pominęłoby studenta: błąd walidacji i bez nowego rekordu. */
	@Test
	void testDodaniaBezPlci() {
		WynikZapisu<Student> wynik = studentService.dodaj("Jan", "Kowal", null);

		Assertions.assertEquals(List.of("Wybierz płeć studenta"), wynik.bledy());
		Assertions.assertEquals(0, studentRepo.count());
	}

	/**
	 * Zmiana niezakwaterowanego studenta. Obiekt z ekranu ma nieaktualny pokój, ale w bazie
	 * student pokoju nie ma i po zapisie nadal nie ma.
	 */
	@Test
	void testZmianyStudenta() {
		Student student = student(null);
		student.setNazwisko(" Nowak ");
		student.setPokoj(pokoj());

		WynikZapisu<Student> wynik = studentService.zmien(student);

		Assertions.assertEquals(List.of(), wynik.bledy());
		Student zBazy = studentRepo.findById(student.getId()).orElseThrow();
		Assertions.assertEquals("Nowak", zBazy.getNazwisko());
		Assertions.assertNull(zBazy.getPokoj());
	}

	/** Zakwaterowanego studenta nie zmieniamy: nowe dane mogłyby nie pasować do pokoju. */
	@Test
	void testZmianyZakwaterowanego() {
		Student student = student(pokoj());
		student.setNazwisko("Nowak");

		WynikZapisu<Student> wynik = studentService.zmien(student);

		Assertions.assertEquals(List.of("Nie można zmienić danych zakwaterowanego studenta. Najpierw opróżnij akademik."),
				wynik.bledy());
		Assertions.assertEquals("Kowal", studentRepo.findById(student.getId()).orElseThrow().getNazwisko());
	}

	/** Niezakwaterowany student znika z bazy. */
	@Test
	void testUsunieciaStudenta() {
		Student student = student(null);

		WynikZapisu<Student> wynik = studentService.usun(student);

		Assertions.assertEquals(List.of(), wynik.bledy());
		Assertions.assertEquals(0, studentRepo.count());
	}

	/** Zakwaterowanego studenta nie kasujemy: zostałoby wolne miejsce bez śladu w kwaterunku. */
	@Test
	void testUsunieciaZakwaterowanego() {
		Student student = student(pokoj());

		WynikZapisu<Student> wynik = studentService.usun(student);

		Assertions.assertEquals(List.of("Nie można usunąć zakwaterowanego studenta Jan Kowal. Najpierw opróżnij akademik."),
				wynik.bledy());
		Assertions.assertEquals(1, studentRepo.count());
	}

	/** Zapis studenta wczytanego przed cudzą zmianą: konflikt, a w bazie zostaje cudza zmiana. */
	@Test
	void testZmianyNieaktualnegoStudenta() {
		Student nieaktualny = student(null);
		zmienNazwisko(nieaktualny.getId(), "Nowak");
		nieaktualny.setNazwisko("Kowalski");

		Assertions.assertThrows(OptimisticLockingFailureException.class, () -> studentService.zmien(nieaktualny));

		Assertions.assertEquals("Nowak", studentRepo.findById(nieaktualny.getId()).orElseThrow().getNazwisko());
	}

	/** Zapis studenta, którego ktoś w międzyczasie usunął: konflikt, a student nie wraca do bazy. */
	@Test
	void testZmianyUsunietegoStudenta() {
		Student nieaktualny = student(null);
		studentRepo.deleteAll();
		nieaktualny.setNazwisko("Kowalski");

		Assertions.assertThrows(OptimisticLockingFailureException.class, () -> studentService.zmien(nieaktualny));

		Assertions.assertEquals(0, studentRepo.count());
	}

	/** Kasowanie studenta wczytanego przed cudzą zmianą: konflikt, bo użytkownik nie widział tego, co kasuje. */
	@Test
	void testUsunieciaNieaktualnegoStudenta() {
		Student nieaktualny = student(null);
		zmienNazwisko(nieaktualny.getId(), "Nowak");

		Assertions.assertThrows(OptimisticLockingFailureException.class, () -> studentService.usun(nieaktualny));

		Assertions.assertEquals(1, studentRepo.count());
	}

	/** Zmiana zrobiona przez kogoś innego: rekord wczytany z bazy, zmieniony i zapisany osobno. */
	private void zmienNazwisko(long id, String nazwisko) {
		Student zBazy = studentRepo.findById(id).orElseThrow();
		zBazy.setNazwisko(nazwisko);
		studentRepo.save(zBazy);
	}

	/** Zapisuje pokój 105 z 2 miejscami. */
	private Pokoj pokoj() {
		Pokoj pokoj = new Pokoj();
		pokoj.setNumerPokoju("105");
		pokoj.setLiczbaMiejsc(2);
		return pokojRepo.save(pokoj);
	}

	/** Zapisuje studenta Jana Kowala, w podanym pokoju albo bez pokoju ({@code null}). */
	private Student student(Pokoj pokoj) {
		Student student = new Student();
		student.setImie("Jan");
		student.setNazwisko("Kowal");
		student.setPlec(Plec.MEZCZYZNA);
		student.setPokoj(pokoj);
		return studentRepo.save(student);
	}
}
