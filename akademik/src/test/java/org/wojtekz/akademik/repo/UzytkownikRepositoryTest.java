package org.wojtekz.akademik.repo;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Rola;
import org.wojtekz.akademik.entity.Uzytkownik;

/**
 * Testy tabeli użytkowników: ograniczenia w bazie i zapis roli.
 * Schemat bazy testowej powstaje z encji, więc to sprawdza też adnotacje encji.
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
class UzytkownikRepositoryTest {

	@Autowired
	private UzytkownikRepository uzytkownikRepo;

	private JdbcTemplate jdbc;

	/** Zwykłe zapytania SQL do tej samej bazy: odczyt kolumn z pominięciem encji. */
	@Autowired
	void setDataSource(DataSource dataSource) {
		this.jdbc = new JdbcTemplate(dataSource);
	}

	@BeforeEach
	@AfterEach
	void wyczyscBaze() {
		uzytkownikRepo.deleteAll();
	}

	/** Dwóch użytkowników z tym samym loginem baza odrzuca. */
	@Test
	void testUnikalnegoLoginu() {
		uzytkownikRepo.saveAndFlush(uzytkownik("kierownik"));

		Assertions.assertThrows(DataIntegrityViolationException.class,
				() -> uzytkownikRepo.saveAndFlush(uzytkownik("kierownik")));
	}

	/**
	 * Rola jest w bazie zapisana nazwą, a nie numerem kolejnym w enumeracji: skrypt
	 * dodający użytkownika wpisuje nazwę, a nowa rola w środku enumeracji nie przesunie
	 * ról już zapisanych.
	 */
	@Test
	void testZapisuRoliNazwa() {
		uzytkownikRepo.saveAndFlush(uzytkownik("kierownik"));

		Assertions.assertEquals("KIEROWNIK",
				jdbc.queryForObject("select rola from uzytkownik where login = ?", String.class, "kierownik"));
	}

	private static Uzytkownik uzytkownik(String login) {
		Uzytkownik uzytkownik = new Uzytkownik();
		uzytkownik.setLogin(login);
		uzytkownik.setHaslo("{bcrypt}$2a$10$skrot");
		uzytkownik.setRola(Rola.KIEROWNIK);
		uzytkownik.setAktywny(true);
		return uzytkownik;
	}
}
