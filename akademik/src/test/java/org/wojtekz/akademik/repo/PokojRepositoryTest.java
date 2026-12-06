package org.wojtekz.akademik.repo;

import java.util.Arrays;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Pokoj;

@SpringJUnitConfig(classes = {TestConfiguration.class})
class PokojRepositoryTest {
	private static final Logger logg = LogManager.getLogger();
	
	private PokojRepository pokojRep;
	private StudentRepository studenciaki;
	private Pokoj pokoj;
	
	@Autowired
	public void setPokojRep(PokojRepository pokojRep) {
		this.pokojRep = pokojRep;
	}

	@Autowired
	public void setStudenciaki(StudentRepository studenciaki) {
		this.studenciaki = studenciaki;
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

	/** Baza odrzuca pokój bez numeru, bez względu na to, którędy przyszedł zapis. */
	@Test
	void testPokojuBezNumeru() {
		Pokoj bezNumeru = nowyPokoj(null, 2);

		Assertions.assertThrows(DataIntegrityViolationException.class, () -> pokojRep.saveAndFlush(bezNumeru));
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
		Pokoj bezMiejsc = nowyPokoj("101", 0);

		Assertions.assertThrows(DataIntegrityViolationException.class, () -> pokojRep.saveAndFlush(bezMiejsc));
	}

	private static Pokoj nowyPokoj(String numer, int miejsc) {
		Pokoj nowy = new Pokoj();
		nowy.setNumerPokoju(numer);
		nowy.setLiczbaMiejsc(miejsc);
		return nowy;
	}

}
