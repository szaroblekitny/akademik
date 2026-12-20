package org.wojtekz.akademik.conf;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationEventPublisher;
import org.springframework.security.authentication.DefaultAuthenticationEventPublisher;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Konfiguracja Spring Security: kto może otworzyć które adresy, logowanie formularzem
 * i wylogowanie.
 * <p>
 * Filtr {@code springSecurityFilterChain} z {@code web.xml} przekazuje każde żądanie
 * do łańcucha filtrów zbudowanego w {@link #lancuchFiltrow(HttpSecurity)}. Użytkowników
 * podaje bean {@link org.wojtekz.akademik.service.UzytkownicyService}, a hasła sprawdza
 * {@link #passwordEncoder()}; Spring Security łączy je sam w {@code DaoAuthenticationProvider}.
 * <p>
 * Ochrona przed CSRF (Cross-Site Request Forgery, podszywaniem się pod żądania zalogowanego
 * użytkownika) jest włączona domyślnie: każde żądanie POST musi mieć token {@code _csrf}.
 * Formularze JSF dostają go z {@code template/csrf.xhtml}.
 * <p>
 * Działa tylko w Tomcacie: testy jednostkowe używają {@code TestConfiguration} bez tej klasy,
 * a logowanie sprawdzają testy E2E.
 *
 * @author Wojciech Zaręba
 */
@Configuration
@EnableWebSecurity
public class BezpieczenstwoConfiguration {

	/** Strona logowania; zwykły formularz HTML wysyłany na {@code /login}. */
	private static final String STRONA_LOGOWANIA = "/login.xhtml";

	/**
	 * Łańcuch filtrów bezpieczeństwa.
	 * <p>
	 * Bez logowania otwierają się tylko strona logowania, zasoby JSF (style, skrypty, obrazki)
	 * i ikona strony, każde także pod przedrostkiem {@code /faces}, bo FacesServlet obsługuje
	 * oba adresy. Ikona musi być otwarta, bo inaczej Spring Security zapamiętałby jej adres
	 * jako stronę, na którą wrócić po zalogowaniu. Pozostałe adresy przenoszą na logowanie,
	 * a po zalogowaniu przeglądarka wraca na stronę, o którą prosiła, albo na stronę główną.
	 *
	 * @param http budowniczy łańcucha filtrów, dostarczany przez {@code @EnableWebSecurity}
	 * @return łańcuch filtrów
	 * @throws Exception gdy konfiguracja jest błędna (taką sygnaturę ma {@code HttpSecurity.build()})
	 */
	@Bean
	public SecurityFilterChain lancuchFiltrow(HttpSecurity http) throws Exception {
		http
			.authorizeHttpRequests(adresy -> adresy
				.requestMatchers(STRONA_LOGOWANIA, "/faces" + STRONA_LOGOWANIA,
						"/jakarta.faces.resource/**", "/faces/jakarta.faces.resource/**",
						"/favicon.ico").permitAll()
				.anyRequest().authenticated())
			.formLogin(logowanie -> logowanie
				.loginPage(STRONA_LOGOWANIA)
				.loginProcessingUrl("/login")
				.defaultSuccessUrl("/faces/akademik.xhtml")
				.failureUrl(STRONA_LOGOWANIA + "?error")
				.permitAll())
			.logout(wylogowanie -> wylogowanie
				.logoutUrl("/logout")
				.logoutSuccessUrl(STRONA_LOGOWANIA + "?logout"))
			.csrf(Customizer.withDefaults());
		return http.build();
	}

	/**
	 * Sprawdzanie haseł. Koder delegujący czyta z przedrostka skrótu, np. {@code {bcrypt}},
	 * którym algorytmem skrót powstał, więc w przyszłości można zmienić algorytm bez
	 * przeliczania starych haseł.
	 *
	 * @return koder haseł z BCrypt jako domyślnym algorytmem
	 */
	@Bean
	public PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

	/**
	 * Zdarzenia logowania jako zdarzenia aplikacji Springa: udane i nieudane logowania
	 * (np. {@code AuthenticationFailureBadCredentialsEvent}) odbiera potem każdy bean z metodą
	 * {@code @EventListener}, u nas {@link org.wojtekz.akademik.service.NieudaneLogowania}.
	 * Spring Security sam szuka beana tego typu i przekazuje mu wyniki logowania.
	 *
	 * @param publikator publikator zdarzeń kontekstu Springa
	 * @return publikator zdarzeń logowania
	 */
	@Bean
	public AuthenticationEventPublisher publikatorZdarzenLogowania(ApplicationEventPublisher publikator) {
		return new DefaultAuthenticationEventPublisher(publikator);
	}
}
