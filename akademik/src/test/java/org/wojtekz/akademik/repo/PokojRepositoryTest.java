package org.wojtekz.akademik.repo;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.sql.DataSource;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.entity.Student;

import jakarta.validation.ConstraintViolationException;

@SpringJUnitConfig(classes = {TestConfiguration.class})
class PokojRepositoryTest {
	private static final Logger logg = LogManager.getLogger();
	
	private PokojRepository pokojRep;
	private StudentRepository studenciaki;
	private JdbcTemplate jdbc;
	private Pokoj pokoj;
	
	@Autowired
	public void setPokojRep(PokojRepository pokojRep) {
		this.pokojRep = pokojRep;
	}

	@Autowired
	public void setStudenciaki(StudentRepository studenciaki) {
		this.studenciaki = studenciaki;
	}

	/** Zwykłe zapytania SQL do tej samej bazy: sprawdzają ograniczenia bazy z pominięciem encji. */
	@Autowired
	public void setDataSource(DataSource dataSource) {
		this.jdbc = new JdbcTemplate(dataSource);
	}


	/**
	 * Wykonuje czynności przygotowawcze przed każdym testem.
	 * Haczyk jest w tym, że nie można skasować pokoi zanim nie skasuje się
	 * studentów, czyli najpierw liczy pokoje w bazie i jeśli są, kasuje
	 * studentów i pokoje - w tej kolejności.
	 * Potem tworzy pokój testowy 100 z jednym miejscem i zapisuje go w bazie; ID nadaje sekwencja.
	 *
	 */
	@BeforeEach
	void before() {
		logg.debug("-----+> Pokoj before początek");
		List<Pokoj> pokoje;

		long ile = pokojRep.count();
		if (ile > 0L) {
			pokoje = pokojRep.findAll();
			logg.trace("Mamy pokoje =====>>> {}", Arrays.toString(pokoje.toArray()));
			studenciaki.deleteAll();
			pokojRep.deleteAll();
		}

		pokoj = nowyPokoj("100", 1);
		pokojRep.save(pokoj);
		logg.debug("-----+> Pokoj before koniec");
	}

	/** Sprzątanie po sobie, żeby pokoje z tej klasy nie wchodziły w drogę innym testom. */
	@AfterEach
	void after() {
		studenciaki.deleteAll();
		pokojRep.deleteAll();
	}


	@Test
	void findAllTest() {
		logg.debug("--------> Pokoj findAllTest method fired");
		
		// test początkowy, czy mamy połączenie z bazą - to nie jest oczywiste :-)
		Assertions.assertNotNull(pokojRep.findAll());
		
		Assertions.assertEquals(pokoj.getId(), pokojRep.findAll().get(0).getId());
		// czyszczenie przed kolejnym testem
		pokojRep.deleteAll();
	}
	
	@Test
	void zapiszIOdczyt() {
		List<Pokoj> listaPokoi;
		logg.debug("----->>> zapiszIOdczyt pokoj method fired");
		pokojRep.save(pokoj);
		logg.trace("----->>> zapiszIOdczyt po save pokoj");
		listaPokoi = pokojRep.findAll();
		Assertions.assertEquals(1, listaPokoi.size());
		pokojRep.deleteAll();
	}

	/**
	 * Zwykły odczyt pokoju nie pobiera listy mieszkańców: Hibernate doczyta ją
	 * dopiero na żądanie. Tak samo przy odczycie jednego pokoju i całej listy.
	 */
	@Test
	void testMieszkancowNaZadanie() {
		zamelduj(pokoj, "Anna");

		Pokoj zBazy = pokojRep.findById(pokoj.getId()).orElseThrow();
		Pokoj zListy = pokojRep.findAll().get(0);

		Assertions.assertAll(
				() -> Assertions.assertFalse(Hibernate.isInitialized(zBazy.getZakwaterowani()),
						"Mieszkańcy nie powinni być pobrani razem z pokojem"),
				() -> Assertions.assertFalse(Hibernate.isInitialized(zListy.getZakwaterowani()),
						"Mieszkańcy nie powinni być pobrani razem z listą pokoi"));
	}

	/**
	 * {@link PokojRepository#wszystkieZMieszkancami()} pobiera mieszkańców od razu,
	 * a każdy pokój jest w wyniku raz, także pokój z kilkoma mieszkańcami i pusty.
	 */
	@Test
	void testWszystkichZMieszkancami() {
		zamelduj(pokoj, "Anna");
		Pokoj dwuosobowy = pokojRep.save(nowyPokoj("102", 2));
		zamelduj(dwuosobowy, "Beata");
		zamelduj(dwuosobowy, "Celina");
		pokojRep.save(nowyPokoj("103", 3));

		List<Pokoj> pokoje = pokojRep.wszystkieZMieszkancami();

		Map<String, Pokoj> wedlugNumeru = pokoje.stream()
				.collect(Collectors.toMap(Pokoj::getNumerPokoju, Function.identity()));
		Assertions.assertAll(
				() -> Assertions.assertEquals(3, pokoje.size(), "Każdy pokój powinien być w wyniku raz"),
				() -> Assertions.assertTrue(pokoje.stream().allMatch(zBazy -> Hibernate.isInitialized(zBazy.getZakwaterowani())),
						"Mieszkańcy powinni być pobrani razem z pokojami"),
				() -> Assertions.assertEquals(1, wedlugNumeru.get("100").getZakwaterowani().size()),
				() -> Assertions.assertEquals(2, wedlugNumeru.get("102").getZakwaterowani().size()),
				() -> Assertions.assertEquals(0, wedlugNumeru.get("103").getZakwaterowani().size()));
	}

	/**
	 * ID nadaje baza: dwa nowe pokoje zapisane bez {@code setId} dostają różne ID
	 * większe od zera i oba trafiają do bazy.
	 */
	@Test
	void testNadawaniaId() {
		pokojRep.deleteAllInBatch();
		Pokoj pierwszy = nowyPokoj("201", 2);
		Pokoj drugi = nowyPokoj("202", 3);

		try {
			Pokoj zapisanyPierwszy = pokojRep.save(pierwszy);
			Pokoj zapisanyDrugi = pokojRep.save(drugi);

			Assertions.assertAll(
					() -> Assertions.assertEquals(2, pokojRep.count(), "Oba pokoje powinny być w bazie"),
					() -> Assertions.assertTrue(zapisanyPierwszy.getId() > 0, "ID powinno być większe od zera"),
					() -> Assertions.assertTrue(zapisanyDrugi.getId() > 0, "ID powinno być większe od zera"),
					() -> Assertions.assertNotEquals(zapisanyPierwszy.getId(), zapisanyDrugi.getId(),
							"Każdy pokój powinien dostać inne ID"));
		} finally {
			// sprzątanie także po nieudanym zapisie, żeby nie psuć innych testów;
			// deleteAllInBatch, bo deleteAll pomija encje z id = 0 (uznaje je za niezapisane)
			pokojRep.deleteAllInBatch();
		}
	}

	/**
	 * Baza odrzuca pokój bez numeru, bez względu na to, którędy przyszedł zapis.
	 * Ograniczenia bazy sprawdzają zwykłe zapytania SQL: encję z błędem odrzuciłby
	 * walidator, zanim zapis dotarłby do bazy ({@link #testWalidacjiPrzedZapisem()}).
	 */
	@Test
	void testPokojuBezNumeru() {
		odrzucaWstawienie(null, 2);
	}

	/** Numer pokoju jest unikalny: pokój 100 zapisał już {@link #before()}. */
	@Test
	void testPowtorzonegoNumeru() {
		Pokoj drugiSto = nowyPokoj("100", 3);

		Assertions.assertThrows(DataIntegrityViolationException.class, () -> pokojRep.saveAndFlush(drugiSto));
	}

	/** Pokój musi mieć co najmniej jedno miejsce. */
	@Test
	void testPokojuBezMiejsc() {
		odrzucaWstawienie("101", 0);
	}

	/** Pokój może mieć najwyżej tyle miejsc, ile przyjmuje schemat pliku danych. */
	@Test
	void testPokojuZaWieluMiejsc() {
		odrzucaWstawienie("101", Pokoj.MAKS_LICZBA_MIEJSC + 1);
	}

	/** Hibernate sprawdza encję walidatorem przed zapisem, więc błędny pokój nie dociera do bazy. */
	@Test
	void testWalidacjiPrzedZapisem() {
		Pokoj zaDuzy = nowyPokoj("101", Pokoj.MAKS_LICZBA_MIEJSC + 1);

		Assertions.assertThrows(ConstraintViolationException.class, () -> pokojRep.saveAndFlush(zaDuzy));
		Assertions.assertEquals(1, pokojRep.count(), "Błędny pokój nie powinien trafić do bazy");
	}

	/**
	 * Sprawdza, że baza odrzuca wiersz pokoju wstawiany zwykłym SQL, z pominięciem encji.
	 * Wiersz, który mimo to wszedłby do bazy, test usuwa sam.
	 */
	private void odrzucaWstawienie(String numer, int miejsc) {
		try {
			Assertions.assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
					"INSERT INTO pokoj (id, numer_pokoju, liczba_miejsc) VALUES (-1, ?, ?)", numer, miejsc));
		} finally {
			jdbc.update("DELETE FROM pokoj WHERE id = -1");
		}
	}

	private static Pokoj nowyPokoj(String numer, int miejsc) {
		Pokoj nowy = new Pokoj();
		nowy.setNumerPokoju(numer);
		nowy.setLiczbaMiejsc(miejsc);
		return nowy;
	}

	/** Zapisuje w bazie nową studentkę o podanym imieniu, zakwaterowaną w zapisanym już pokoju. */
	private void zamelduj(Pokoj zapisany, String imie) {
		Student studentka = new Student();
		studentka.setImie(imie);
		studentka.setNazwisko("Nowak");
		studentka.setPlec(Plec.KOBIETA);
		zapisany.zakwateruj(studentka);
		studenciaki.save(studentka);
	}

}
