package org.wojtekz.akademik.namedbean;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Testy odczytu uprawnień z kontekstu Spring Security. Kontekst jest ustawiany ręcznie,
 * tak jak robi to filtr Spring Security dla zalogowanego użytkownika.
 */
class UprawnieniaTest {

	private final Uprawnienia uprawnienia = new Uprawnienia();

	@AfterEach
	void wyczyscKontekst() {
		SecurityContextHolder.clearContext();
	}

	/** Kierownik zmienia dane. */
	@Test
	void testKierownika() {
		zaloguj("ROLE_KIEROWNIK");

		Assertions.assertTrue(uprawnienia.isMozeZmieniac());
	}

	/** Rola PODGLAD tylko ogląda. */
	@Test
	void testPodgladu() {
		zaloguj("ROLE_PODGLAD");

		Assertions.assertFalse(uprawnienia.isMozeZmieniac());
	}

	/** Bez zalogowanego użytkownika (pusty kontekst) nie ma uprawnień. */
	@Test
	void testBezLogowania() {
		Assertions.assertFalse(uprawnienia.isMozeZmieniac());
	}

	/** Ustawia w kontekście zalogowanego użytkownika z podaną rolą. */
	private static void zaloguj(String rola) {
		SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken
				.authenticated("jan", null, AuthorityUtils.createAuthorityList(rola)));
	}
}
