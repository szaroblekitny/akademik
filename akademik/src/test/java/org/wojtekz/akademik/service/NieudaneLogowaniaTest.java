package org.wojtekz.akademik.service;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationFailureDisabledEvent;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Rola;
import org.wojtekz.akademik.entity.Uzytkownik;
import org.wojtekz.akademik.repo.UzytkownikRepository;
import org.wojtekz.akademik.util.ZapisLogu;

/**
 * Testy ostrzeżeń o nieudanych logowaniach. Zdarzenia, które w Tomcacie publikuje
 * Spring Security, test przekazuje metodom wprost. Każdy test sprawdza całą treść wpisu,
 * więc także to, że nie ma w nim wpisanego loginu ani hasła.
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
class NieudaneLogowaniaTest {

	@Autowired
	private NieudaneLogowania nieudaneLogowania;

	@Autowired
	private UzytkownikRepository uzytkownikRepo;

	private ZapisLogu zapisLogu;

	@BeforeEach
	void przygotuj() {
		uzytkownikRepo.deleteAll();
		zapisLogu = ZapisLogu.podepnij(NieudaneLogowania.class);
	}

	@AfterEach
	void posprzataj() {
		zapisLogu.close();
		uzytkownikRepo.deleteAll();
	}

	/** Złe hasło istniejącego użytkownika: ostrzeżenie z jego ID. */
	@Test
	void testZlegoHaslaZnanegoUzytkownika() {
		long id = zapisz("szef", true);

		nieudaneLogowania.zleHaslo(new AuthenticationFailureBadCredentialsEvent(
				proba("szef"), new BadCredentialsException("Bad credentials")));

		Assertions.assertEquals(List.of("WARN Nieudane logowanie: złe hasło użytkownika o ID " + id),
				zapisLogu.wpisy());
	}

	/** Nieznany login: ostrzeżenie bez ID i bez wpisanego tekstu. */
	@Test
	void testNieznanegoLoginu() {
		zapisz("szef", true);

		nieudaneLogowania.zleHaslo(new AuthenticationFailureBadCredentialsEvent(
				proba("Jan Kowalski"), new BadCredentialsException("Bad credentials")));

		Assertions.assertEquals(List.of("WARN Nieudane logowanie: nieznany login"), zapisLogu.wpisy());
	}

	/** Próba na nieaktywne konto: ostrzeżenie z ID użytkownika. */
	@Test
	void testNieaktywnegoKonta() {
		long id = zapisz("podglad", false);

		nieudaneLogowania.nieaktywneKonto(new AuthenticationFailureDisabledEvent(
				proba("podglad"), new DisabledException("User is disabled")));

		Assertions.assertEquals(List.of("WARN Nieudane logowanie: konto nieaktywne, użytkownik o ID " + id),
				zapisLogu.wpisy());
	}

	/** Próba logowania tak, jak widzi ją Spring Security: wpisany login i hasło. */
	private static UsernamePasswordAuthenticationToken proba(String login) {
		return UsernamePasswordAuthenticationToken.unauthenticated(login, "tajne-haslo");
	}

	private long zapisz(String login, boolean aktywny) {
		Uzytkownik uzytkownik = new Uzytkownik();
		uzytkownik.setLogin(login);
		uzytkownik.setHaslo("{bcrypt}$2a$10$skrot");
		uzytkownik.setRola(Rola.KIEROWNIK);
		uzytkownik.setAktywny(aktywny);
		return uzytkownikRepo.save(uzytkownik).getId();
	}
}
