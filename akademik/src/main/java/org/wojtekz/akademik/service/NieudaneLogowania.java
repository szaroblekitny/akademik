package org.wojtekz.akademik.service;

import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationEvent;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationFailureDisabledEvent;
import org.springframework.stereotype.Component;
import org.wojtekz.akademik.entity.Uzytkownik;
import org.wojtekz.akademik.repo.UzytkownikRepository;

/**
 * Ostrzeżenia w logu o nieudanych logowaniach, żeby było widać zgadywanie haseł.
 * <p>
 * Spring Security po nieudanym logowaniu publikuje zdarzenie aplikacji (bean
 * {@code AuthenticationEventPublisher} w {@code BezpieczenstwoConfiguration}), a metody
 * z {@link EventListener} tej klasy je odbierają. Błędy wewnętrzne, np. brak połączenia
 * z bazą, Spring Security loguje sam jako ERROR, więc tu ich nie ma.
 * <p>
 * Log nie zawiera danych osobowych: ani wpisanego loginu (bywa nazwiskiem albo przez pomyłkę
 * hasłem), ani adresu IP. Przy istniejącym loginie jest ID użytkownika, więc wiele wpisów
 * z tym samym ID wskazuje na zgadywanie jego hasła.
 *
 * @author Wojciech Zaręba
 */
@Component
public class NieudaneLogowania {
	private static final Logger logg = LogManager.getLogger();

	private final UzytkownikRepository uzytkownikRepo;

	public NieudaneLogowania(UzytkownikRepository uzytkownikRepo) {
		this.uzytkownikRepo = uzytkownikRepo;
	}

	/**
	 * Złe hasło albo nieznany login. Spring Security zgłasza oba przypadki tym samym
	 * zdarzeniem, żeby na zewnątrz nie zdradzać, które loginy istnieją; w logu je rozróżniamy.
	 *
	 * @param zdarzenie zdarzenie nieudanego logowania z wpisanym loginem
	 */
	@EventListener
	public void zleHaslo(AuthenticationFailureBadCredentialsEvent zdarzenie) {
		idUzytkownika(zdarzenie).ifPresentOrElse(
				id -> logg.warn("Nieudane logowanie: złe hasło użytkownika o ID {}", id),
				() -> logg.warn("Nieudane logowanie: nieznany login"));
	}

	/**
	 * Próba logowania na nieaktywne konto. Spring Security sprawdza aktywność konta
	 * przed hasłem, więc to zdarzenie przychodzi bez względu na to, czy hasło było dobre.
	 *
	 * @param zdarzenie zdarzenie nieudanego logowania z wpisanym loginem
	 */
	@EventListener
	public void nieaktywneKonto(AuthenticationFailureDisabledEvent zdarzenie) {
		idUzytkownika(zdarzenie).ifPresentOrElse(
				id -> logg.warn("Nieudane logowanie: konto nieaktywne, użytkownik o ID {}", id),
				() -> logg.warn("Nieudane logowanie: nieznany login"));
	}

	/**
	 * ID użytkownika o loginie wpisanym przy logowaniu.
	 *
	 * @param zdarzenie zdarzenie logowania
	 * @return ID albo pusty wynik, gdy takiego loginu nie ma
	 */
	private Optional<Long> idUzytkownika(AbstractAuthenticationEvent zdarzenie) {
		return uzytkownikRepo.findByLogin(zdarzenie.getAuthentication().getName()).map(Uzytkownik::getId);
	}
}
