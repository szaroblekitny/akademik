package org.wojtekz.akademik.repo;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.entity.Student;

/**
 * Mechanizmy samej bazy, które chronią dane przy równoczesnej pracy kilku osób:
 * <ul>
 * <li>triggery podnoszące numer wersji wiersza ({@code trigger_wersji.sql}), dzięki którym
 * aplikacja zauważa także zmiany zrobione z jej pominięciem, zwykłym SQL;</li>
 * <li>limit czekania na zablokowany wiersz ({@code limit_czekania.sql}).</li>
 * </ul>
 * Zmiany „z zewnątrz” robi tu {@link JdbcTemplate}, a zmiany aplikacji repozytoria.
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
class WersjeIBlokadyTest {

	/** Dłużej niż limit w bazie (5 s), żeby wolniejszy komputer nie psuł testu. */
	private static final int NAJDLUZSZE_CZEKANIE_W_SEKUNDACH = 15;

	private PokojRepository pokojRepo;
	private StudentRepository studentRepo;
	private JdbcTemplate jdbc;
	private TransactionTemplate transakcja;

	private long idPokoju;
	private long idStudenta;

	@Autowired
	void setPokojRepo(PokojRepository pokojRepo) {
		this.pokojRepo = pokojRepo;
	}

	@Autowired
	void setStudentRepo(StudentRepository studentRepo) {
		this.studentRepo = studentRepo;
	}

	@Autowired
	void setDataSource(DataSource dataSource) {
		this.jdbc = new JdbcTemplate(dataSource);
	}

	@Autowired
	void setMenedzerTransakcji(PlatformTransactionManager menedzerTransakcji) {
		this.transakcja = new TransactionTemplate(menedzerTransakcji);
	}

	/** Jeden pokój z 4 miejscami i jeden student; oba rekordy są nowe, więc w wersji 0. */
	@BeforeEach
	void zapiszDane() {
		wyczyscBaze();
		Pokoj pokoj = new Pokoj();
		pokoj.setNumerPokoju("101");
		pokoj.setLiczbaMiejsc(4);
		idPokoju = pokojRepo.save(pokoj).getId();
		Student student = new Student();
		student.setImie("Adam");
		student.setNazwisko("Testowy");
		student.setPlec(Plec.MEZCZYZNA);
		idStudenta = studentRepo.save(student).getId();
	}

	@AfterEach
	void wyczyscBaze() {
		studentRepo.deleteAll();
		pokojRepo.deleteAll();
	}

	/** Zwykły UPDATE pokoju podnosi wersję, choć o niej nie wspomina. */
	@Test
	void testWersjiPokojuPoZmianieWSql() {
		jdbc.update("UPDATE pokoj SET liczba_miejsc = 3 WHERE id = ?", idPokoju);

		Assertions.assertEquals(1, wersjaPokoju());
	}

	/** Tabela studentów ma własny trigger, więc i własny test. */
	@Test
	void testWersjiStudentaPoZmianieWSql() {
		jdbc.update("UPDATE student SET nazwisko = 'Poprawiony' WHERE id = ?", idStudenta);

		Assertions.assertEquals(1, wersjaStudenta());
	}

	/**
	 * Przy zmianie z aplikacji wersję podnoszą i Hibernate, i trigger, ale razem tylko o jeden.
	 * Encja ma po zapisie tę samą wersję co wiersz, więc można ją od razu zmienić drugi raz.
	 */
	@Test
	void testWersjiPoDwochZmianachWAplikacji() {
		Pokoj pokoj = pokojRepo.findById(idPokoju).orElseThrow();
		pokoj.setLiczbaMiejsc(3);
		Pokoj poPierwszej = pokojRepo.saveAndFlush(pokoj);
		Assertions.assertEquals(1, wersjaPokoju(), "----> wersja po pierwszej zmianie");

		poPierwszej.setLiczbaMiejsc(2);
		pokojRepo.saveAndFlush(poPierwszej);
		Assertions.assertEquals(2, wersjaPokoju(), "----> wersja po drugiej zmianie");
	}

	/** Po to jest trigger: aplikacja nie nadpisuje po cichu zmiany zrobionej ręcznie w bazie. */
	@Test
	void testZapisuPoZmianieWSql() {
		Pokoj wczytanyWczesniej = pokojRepo.findById(idPokoju).orElseThrow();
		jdbc.update("UPDATE pokoj SET liczba_miejsc = 3 WHERE id = ?", idPokoju);

		wczytanyWczesniej.setLiczbaMiejsc(1);

		Assertions.assertThrows(OptimisticLockingFailureException.class,
				() -> pokojRepo.saveAndFlush(wczytanyWczesniej));
		Assertions.assertEquals(3, liczbaMiejsc(), "----> ręczna zmiana została");
	}

	/**
	 * Zapis pokoju zablokowanego przez kogoś innego nie czeka bez końca, tylko kończy się
	 * wyjątkiem, który bean zamienia na komunikat o blokadzie. Trwa tyle, ile limit w bazie.
	 * <p>
	 * Zapis działa w osobnym wątku, bo bez limitu czekałby na transakcję, którą ten test sam
	 * trzyma otwartą, czyli zawsze. Tak test przestaje czekać i pada, a koniec transakcji
	 * zwalnia blokadę i wątek może się skończyć.
	 */
	@Test
	void testCzekaniaNaZablokowanyPokoj() {
		Pokoj zmieniany = pokojRepo.findById(idPokoju).orElseThrow();
		zmieniany.setLiczbaMiejsc(1);

		// zamknięcie wykonawcy na końcu bloku czeka na jego wątek, więc sprzątanie po teście
		// nie spotka się z niedokończonym zapisem
		try (ExecutorService drugaOsoba = Executors.newSingleThreadExecutor()) {
			transakcja.executeWithoutResult(stan -> {
				// blokada wiersza trwa do końca tej transakcji
				jdbc.update("UPDATE pokoj SET liczba_miejsc = 3 WHERE id = ?", idPokoju);

				Future<Pokoj> zapis = drugaOsoba.submit(() -> pokojRepo.saveAndFlush(zmieniany));

				ExecutionException blad = Assertions.assertThrows(ExecutionException.class,
						() -> zapis.get(NAJDLUZSZE_CZEKANIE_W_SEKUNDACH, TimeUnit.SECONDS));
				Assertions.assertInstanceOf(PessimisticLockingFailureException.class, blad.getCause());
			});
		}

		Assertions.assertEquals(3, liczbaMiejsc(), "----> została zmiana tego, kto był pierwszy");
	}

	private int wersjaPokoju() {
		return jdbc.queryForObject("SELECT wersja FROM pokoj WHERE id = ?", Integer.class, idPokoju);
	}

	private int wersjaStudenta() {
		return jdbc.queryForObject("SELECT wersja FROM student WHERE id = ?", Integer.class, idStudenta);
	}

	private int liczbaMiejsc() {
		return jdbc.queryForObject("SELECT liczba_miejsc FROM pokoj WHERE id = ?", Integer.class, idPokoju);
	}
}
