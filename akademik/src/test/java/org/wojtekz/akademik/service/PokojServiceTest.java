package org.wojtekz.akademik.service;

import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;

/**
 * Testy reguł dodawania, zmiany i usuwania pokoi na bazie testowej. Każdy test sprawdza
 * wynik usługi i stan w bazie, bo przy błędzie w danych baza ma zostać nietknięta.
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
// metody zmieniające dane wolno wołać tylko kierownikowi
@WithMockUser(roles = "KIEROWNIK")
class PokojServiceTest {

	@Autowired
	private PokojService pokojService;

	@Autowired
	private PokojRepository pokojRepo;

	@Autowired
	private StudentRepository studentRepo;

	@Autowired
	private DataSource dataSource;

	@Autowired
	private PlatformTransactionManager menedzerTransakcji;

	@BeforeEach
	@AfterEach
	void wyczyscBaze() {
		studentRepo.deleteAll();
		pokojRepo.deleteAll();
	}

	/** Nowy pokój: zapisany z ID z sekwencji, numer bez spacji na brzegach. */
	@Test
	void testDodaniaPokoju() {
		WynikZapisu<Pokoj> wynik = pokojService.dodaj(" 105 ", 3);

		Assertions.assertEquals(List.of(), wynik.bledy());
		Pokoj zBazy = pokojRepo.findById(wynik.obiekt().getId()).orElseThrow();
		Assertions.assertEquals("105", zBazy.getNumerPokoju());
		Assertions.assertEquals(3, zBazy.getLiczbaMiejsc());
	}

	/** Numer zajęty przez inny pokój: błąd i bez nowego rekordu. */
	@Test
	void testDodaniaZajetegoNumeru() {
		pokoj("105");

		WynikZapisu<Pokoj> wynik = pokojService.dodaj("105", 3);

		Assertions.assertEquals(List.of("Pokój o numerze 105 już jest"), wynik.bledy());
		Assertions.assertEquals(1, pokojRepo.count());
	}

	/** Numery różniące się tylko liczbą spacji to ten sam numer; schemat pliku też ich nie rozróżnia. */
	@Test
	void testDodaniaNumeruZPodwojnaSpacja() {
		pokoj("1 A");

		WynikZapisu<Pokoj> wynik = pokojService.dodaj("1  A", 3);

		Assertions.assertEquals(List.of("Pokój o numerze 1 A już jest"), wynik.bledy());
		Assertions.assertEquals(1, pokojRepo.count());
	}

	/** Brak liczby miejsc (przeglądarka nie musi przestrzegać required): błąd walidacji. */
	@Test
	void testDodaniaBezLiczbyMiejsc() {
		WynikZapisu<Pokoj> wynik = pokojService.dodaj("106", null);

		Assertions.assertEquals(List.of("Liczba miejsc musi wynosić od 1 do 20"), wynik.bledy());
		Assertions.assertEquals(0, pokojRepo.count());
	}

	/** Zmiana liczby miejsc pustego pokoju przy tym samym numerze: pokój nie jest duplikatem siebie. */
	@Test
	void testZmianyPokoju() {
		Pokoj pokoj = pokoj("105");
		pokoj.setLiczbaMiejsc(4);

		WynikZapisu<Pokoj> wynik = pokojService.zmien(pokoj);

		Assertions.assertEquals(List.of(), wynik.bledy());
		Assertions.assertEquals(4, pokojRepo.findById(pokoj.getId()).orElseThrow().getLiczbaMiejsc());
	}

	/** Zmiana numeru na numer innego pokoju: błąd, w bazie stary numer. */
	@Test
	void testZmianyNaNumerInnegoPokoju() {
		pokoj("101");
		Pokoj pokoj = pokoj("102");
		pokoj.setNumerPokoju("101");

		WynikZapisu<Pokoj> wynik = pokojService.zmien(pokoj);

		Assertions.assertEquals(List.of("Pokój o numerze 101 już jest"), wynik.bledy());
		Assertions.assertEquals("102", pokojRepo.findById(pokoj.getId()).orElseThrow().getNumerPokoju());
	}

	/** Przy zmianie numeru obowiązuje ta sama reguła spacji co przy dodawaniu. */
	@Test
	void testZmianyNaNumerZPodwojnaSpacja() {
		pokoj("1 A");
		Pokoj pokoj = pokoj("102");
		pokoj.setNumerPokoju("1  A");

		WynikZapisu<Pokoj> wynik = pokojService.zmien(pokoj);

		Assertions.assertEquals(List.of("Pokój o numerze 1 A już jest"), wynik.bledy());
		Assertions.assertEquals("102", pokojRepo.findById(pokoj.getId()).orElseThrow().getNumerPokoju());
	}

	/** Pokoju z mieszkańcami nie zmieniamy: mniej miejsc niż mieszkańców byłoby błędem. */
	@Test
	void testZmianyZamieszkanegoPokoju() {
		Pokoj pokoj = pokoj("105");
		mieszkaniec(pokoj);
		pokoj.setLiczbaMiejsc(1);

		WynikZapisu<Pokoj> wynik = pokojService.zmien(pokoj);

		Assertions.assertEquals(List.of("Nie można zmienić tego pokoju, bo ktoś w nim mieszka (liczba mieszkańców: 1)."
				+ " Najpierw opróżnij akademik."), wynik.bledy());
		Assertions.assertEquals(2, pokojRepo.findById(pokoj.getId()).orElseThrow().getLiczbaMiejsc());
	}

	/** Pusty pokój znika z bazy. */
	@Test
	void testUsunieciaPokoju() {
		Pokoj pokoj = pokoj("105");

		WynikZapisu<Pokoj> wynik = pokojService.usun(pokoj);

		Assertions.assertEquals(List.of(), wynik.bledy());
		Assertions.assertEquals(0, pokojRepo.count());
	}

	/** Pokoju z mieszkańcami nie kasujemy: komunikat zamiast błędu klucza obcego. */
	@Test
	void testUsunieciaZamieszkanegoPokoju() {
		Pokoj pokoj = pokoj("105");
		mieszkaniec(pokoj);

		WynikZapisu<Pokoj> wynik = pokojService.usun(pokoj);

		Assertions.assertEquals(List.of("Nie można usunąć pokoju 105, bo ktoś w nim mieszka (liczba mieszkańców: 1)."
				+ " Najpierw opróżnij akademik."), wynik.bledy());
		Assertions.assertEquals(1, pokojRepo.count());
	}

	/** Zapis pokoju wczytanego przed cudzą zmianą: konflikt, a w bazie zostaje cudza zmiana. */
	@Test
	void testZmianyNieaktualnegoPokoju() {
		Pokoj nieaktualny = pokoj("105");
		zmienMiejsca(nieaktualny.getId(), 4);
		nieaktualny.setLiczbaMiejsc(3);

		Assertions.assertThrows(OptimisticLockingFailureException.class, () -> pokojService.zmien(nieaktualny));

		Assertions.assertEquals(4, pokojRepo.findById(nieaktualny.getId()).orElseThrow().getLiczbaMiejsc());
	}

	/** Zapis pokoju, który ktoś w międzyczasie usunął: konflikt, a pokój nie wraca do bazy. */
	@Test
	void testZmianyUsunietegoPokoju() {
		Pokoj nieaktualny = pokoj("105");
		pokojRepo.deleteAll();
		nieaktualny.setLiczbaMiejsc(3);

		Assertions.assertThrows(OptimisticLockingFailureException.class, () -> pokojService.zmien(nieaktualny));

		Assertions.assertEquals(0, pokojRepo.count());
	}

	/** Kasowanie pokoju wczytanego przed cudzą zmianą: konflikt, bo użytkownik nie widział tego, co kasuje. */
	@Test
	void testUsunieciaNieaktualnegoPokoju() {
		Pokoj nieaktualny = pokoj("105");
		zmienMiejsca(nieaktualny.getId(), 4);

		Assertions.assertThrows(OptimisticLockingFailureException.class, () -> pokojService.usun(nieaktualny));

		Assertions.assertEquals(1, pokojRepo.count());
	}

	/**
	 * Dwie osoby naraz dodają pokój 105: sprawdzenie numeru jeszcze nie widzi cudzego pokoju,
	 * więc drugi zapis odrzuca dopiero baza. To nadal błąd w danych, z tym samym komunikatem.
	 */
	@Test
	void testDodaniaNumeruZajetegoWTrakcie() throws Exception {
		gdyKtosDodajePokoj("105", () -> {
			ZajetyNumerException zajety = Assertions.assertThrows(ZajetyNumerException.class,
					() -> pokojService.dodaj("105", 3));
			Assertions.assertEquals("Pokój o numerze 105 już jest", zajety.getMessage());
		});

		Assertions.assertEquals(1, pokojRepo.count());
	}

	/** Tak samo przy zmianie numeru: w bazie zostaje stary. */
	@Test
	void testZmianyNaNumerZajetyWTrakcie() throws Exception {
		Pokoj pokoj = pokoj("102");
		pokoj.setNumerPokoju("105");

		gdyKtosDodajePokoj("105", () -> {
			ZajetyNumerException zajety = Assertions.assertThrows(ZajetyNumerException.class,
					() -> pokojService.zmien(pokoj));
			Assertions.assertEquals("Pokój o numerze 105 już jest", zajety.getMessage());
		});

		Assertions.assertEquals("102", pokojRepo.findById(pokoj.getId()).orElseThrow().getNumerPokoju());
	}

	/** Złamanie innego ograniczenia bazy to błąd w programie, więc wyjątek wychodzi bez zmian. */
	@Test
	void testInnegoOgraniczenia() {
		DataIntegrityViolationException inne = new DataIntegrityViolationException("inne ograniczenie",
				new org.hibernate.exception.ConstraintViolationException("inne", new SQLException(), "pokoj_liczba_miejsc_check"));
		PokojRepository repozytorium = Mockito.mock(PokojRepository.class);
		Mockito.when(repozytorium.saveAndFlush(Mockito.any())).thenThrow(inne);
		PokojService usluga = new PokojService(repozytorium, Mockito.mock(StudentRepository.class),
				Mockito.mock(WalidatorEncji.class));
		Pokoj pokoj = new Pokoj();
		pokoj.setNumerPokoju("105");

		Assertions.assertSame(inne,
				Assertions.assertThrows(DataIntegrityViolationException.class, () -> usluga.zmien(pokoj)));
	}

	/**
	 * Wykonuje pracę w chwili, gdy ktoś inny dodał pokój, ale jeszcze nie zatwierdził transakcji.
	 * Zapis tego samego numeru czeka wtedy w bazie na wynik cudzej transakcji. Gdy test widzi,
	 * że ktoś czeka, zatwierdza ją, więc kolejność zdarzeń jest zawsze ta sama.
	 *
	 * @param numer numer pokoju dodawanego przez drugą osobę
	 * @param praca zapis, który ma trafić na zajęty numer
	 */
	private void gdyKtosDodajePokoj(String numer, Executable praca) throws Exception {
		CountDownLatch dodany = new CountDownLatch(1);
		TransactionTemplate transakcja = new TransactionTemplate(menedzerTransakcji);
		try (ExecutorService drugaOsoba = Executors.newSingleThreadExecutor()) {
			Future<?> cudzyZapis = drugaOsoba.submit(() -> transakcja.executeWithoutResult(stan -> {
				pokoj(numer);
				pokojRepo.flush();
				dodany.countDown();
				poczekajAzKtosCzeka();
			}));
			Assertions.assertTrue(dodany.await(10, TimeUnit.SECONDS), "----> druga osoba nie dodała pokoju");
			try {
				praca.execute();
			} catch (Exception | Error blad) {
				throw blad;
			} catch (Throwable blad) {
				throw new IllegalStateException(blad);
			}
			cudzyZapis.get();
		}
	}

	/** Czeka, aż jakaś sesja bazy stanie na blokadzie; najwyżej 4 s, czyli krócej niż limit w bazie. */
	private void poczekajAzKtosCzeka() {
		JdbcTemplate jdbc = new JdbcTemplate(dataSource);
		long koniec = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
		while (System.nanoTime() < koniec
				&& jdbc.queryForObject("SELECT count(*) FROM pg_locks WHERE NOT granted", Integer.class) == 0) {
			try {
				Thread.sleep(20);
			} catch (InterruptedException przerwanie) {
				Thread.currentThread().interrupt();
				return;
			}
		}
	}

	/** Zmiana zrobiona przez kogoś innego: rekord wczytany z bazy, zmieniony i zapisany osobno. */
	private void zmienMiejsca(long id, int liczbaMiejsc) {
		Pokoj zBazy = pokojRepo.findById(id).orElseThrow();
		zBazy.setLiczbaMiejsc(liczbaMiejsc);
		pokojRepo.save(zBazy);
	}

	/** Zapisuje pusty pokój o podanym numerze i 2 miejscach. */
	private Pokoj pokoj(String numer) {
		Pokoj pokoj = new Pokoj();
		pokoj.setNumerPokoju(numer);
		pokoj.setLiczbaMiejsc(2);
		return pokojRepo.save(pokoj);
	}

	/** Zapisuje studenta mieszkającego w podanym pokoju. */
	private void mieszkaniec(Pokoj pokoj) {
		Student student = new Student();
		student.setImie("Jan");
		student.setNazwisko("Kowal");
		student.setPlec(Plec.MEZCZYZNA);
		student.setPokoj(pokoj);
		studentRepo.save(student);
	}
}
