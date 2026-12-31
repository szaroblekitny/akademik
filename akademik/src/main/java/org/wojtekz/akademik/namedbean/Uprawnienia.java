package org.wojtekz.akademik.namedbean;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Uprawnienia zalogowanego użytkownika dla stron JSF, np.
 * {@code rendered="#{uprawnienia.mozeZmieniac}"}.
 * <p>
 * Strony ukrywają przed rolą PODGLAD wszystko, co zmienia dane. JSF nie przetwarza
 * komponentów z {@code rendered="false"}, więc ukrytego przycisku nie da się wywołać
 * nawet podrobionym żądaniem. Inaczej jest z edycją w wierszu: jej zdarzenia należą do tabeli,
 * którą widzą wszyscy, więc podrobione żądanie dojdzie do beana. Zapis zatrzymuje wtedy druga
 * zapora, {@code @PreAuthorize} na usługach, która chroni wszystkie operacje zmieniające dane.
 * <p>
 * Bean jest jeden na aplikację, bo nie ma stanu: użytkownika czyta przy każdym wywołaniu
 * z {@link SecurityContextHolder}, który filtr Spring Security wypełnia dla każdego żądania.
 *
 * @author Wojciech Zaręba
 */
@Component
public class Uprawnienia {

	private static final String KIEROWNIK = "ROLE_KIEROWNIK";

	/**
	 * @return {@code true}, gdy zalogowany użytkownik może zmieniać dane (rola KIEROWNIK)
	 */
	public boolean isMozeZmieniac() {
		Authentication zalogowany = SecurityContextHolder.getContext().getAuthentication();
		return zalogowany != null && zalogowany.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.anyMatch(KIEROWNIK::equals);
	}
}
