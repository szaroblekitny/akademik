package org.wojtekz.akademik.service;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Rola;
import org.wojtekz.akademik.entity.Uzytkownik;
import org.wojtekz.akademik.repo.UzytkownikRepository;

/**
 * Testy źródła użytkowników dla Spring Security: użytkownicy zapisani w bazie testowej
 * i odczytani tak, jak przy logowaniu.
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
class UzytkownicyServiceTest {

	/** Przykładowy skrót BCrypt z przedrostkiem algorytmu; usługa przekazuje go bez zmian. */
	private static final String SKROT = "{bcrypt}$2a$10$abcdefghijklmnopqrstuuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0";

	@Autowired
	private UzytkownicyService uzytkownicyService;

	@Autowired
	private UzytkownikRepository uzytkownikRepo;

	@BeforeEach
	@AfterEach
	void wyczyscBaze() {
		uzytkownikRepo.deleteAll();
	}

	/**
	 * Aktywny kierownik: login i skrót hasła z bazy, jedno uprawnienie {@code ROLE_KIEROWNIK}.
	 */
	@Test
	void testAktywnegoUzytkownika() {
		zapisz("kierownik", Rola.KIEROWNIK, true);

		UserDetails uzytkownik = uzytkownicyService.loadUserByUsername("kierownik");

		Assertions.assertEquals("kierownik", uzytkownik.getUsername());
		Assertions.assertEquals(SKROT, uzytkownik.getPassword());
		Assertions.assertEquals(List.of("ROLE_KIEROWNIK"),
				uzytkownik.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
		Assertions.assertTrue(uzytkownik.isEnabled());
	}

	/**
	 * Nieznany login: wyjątek, po którym Spring Security odrzuca logowanie
	 * tym samym komunikatem co przy złym haśle.
	 */
	@Test
	void testNieznanegoUzytkownika() {
		zapisz("kierownik", Rola.KIEROWNIK, true);

		Assertions.assertThrows(UsernameNotFoundException.class,
				() -> uzytkownicyService.loadUserByUsername("ktos"));
	}

	/**
	 * Nieaktywny użytkownik jest odczytany, ale jako wyłączony, więc Spring Security
	 * go nie wpuści.
	 */
	@Test
	void testNieaktywnegoUzytkownika() {
		zapisz("podglad", Rola.PODGLAD, false);

		UserDetails uzytkownik = uzytkownicyService.loadUserByUsername("podglad");

		Assertions.assertFalse(uzytkownik.isEnabled());
		Assertions.assertEquals(List.of("ROLE_PODGLAD"),
				uzytkownik.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
	}

	private void zapisz(String login, Rola rola, boolean aktywny) {
		Uzytkownik uzytkownik = new Uzytkownik();
		uzytkownik.setLogin(login);
		uzytkownik.setHaslo(SKROT);
		uzytkownik.setRola(rola);
		uzytkownik.setAktywny(aktywny);
		uzytkownikRepo.save(uzytkownik);
	}
}
