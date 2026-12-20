package org.wojtekz.akademik.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.wojtekz.akademik.entity.Uzytkownik;
import org.wojtekz.akademik.repo.UzytkownikRepository;

/**
 * Źródło użytkowników dla Spring Security: przy logowaniu podaje login,
 * skrót hasła i rolę użytkownika z bazy.
 * <p>
 * Hasła nie sprawdza ta klasa, tylko {@code DaoAuthenticationProvider} Spring Security:
 * bierze stąd skrót i porównuje go z hasłem z formularza przez {@code PasswordEncoder}.
 * Sprawdza też, czy użytkownik jest aktywny ({@link UserDetails#isEnabled()}).
 * <p>
 * Bez {@code @Transactional}: jedno zapytanie przez repozytorium, którego metody Spring Data
 * i tak wykonuje w transakcji tylko do odczytu, a encja nie ma relacji doczytywanych później.
 * Przy {@code @Transactional} Spring owinąłby tę klasę w proxy JDK, bo implementuje interfejs;
 * takie proxy ma tylko typ {@link UserDetailsService}, a nie {@code UzytkownicyService}.
 * <p>
 * Log nie zawiera loginów, tylko ID użytkownika.
 *
 * @author Wojciech Zaręba
 */
@Service
public class UzytkownicyService implements UserDetailsService {
	private static final Logger logg = LogManager.getLogger();

	private final UzytkownikRepository uzytkownikRepo;

	public UzytkownicyService(UzytkownikRepository uzytkownikRepo) {
		this.uzytkownikRepo = uzytkownikRepo;
	}

	/**
	 * Odczytuje użytkownika do logowania. Rola trafia do Spring Security jako uprawnienie
	 * {@code ROLE_} z nazwą roli, np. {@code ROLE_KIEROWNIK}.
	 *
	 * @param login login z formularza logowania
	 * @return dane użytkownika dla Spring Security
	 * @throws UsernameNotFoundException gdy nie ma takiego loginu; Spring Security pokazuje
	 *         wtedy ten sam komunikat co przy złym haśle, żeby nie zdradzać, które loginy istnieją
	 */
	@Override
	public UserDetails loadUserByUsername(String login) {
		Uzytkownik uzytkownik = uzytkownikRepo.findByLogin(login)
				.orElseThrow(() -> new UsernameNotFoundException("Nie ma użytkownika o podanym loginie"));
		logg.debug("Logowanie użytkownika o ID {}", uzytkownik.getId());
		return User.withUsername(uzytkownik.getLogin())
				.password(uzytkownik.getHaslo())
				.roles(uzytkownik.getRola().name())
				.disabled(!uzytkownik.isAktywny())
				.build();
	}
}
