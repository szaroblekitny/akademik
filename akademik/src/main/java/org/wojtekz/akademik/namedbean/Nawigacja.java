package org.wojtekz.akademik.namedbean;

import jakarta.faces.context.FacesContext;

import org.springframework.stereotype.Component;

/**
 * Nawigacja JSF po działaniach, które zmieniają dane widoczne w tabelach (kwaterowanie,
 * opróżnienie, import).
 * <p>
 * Beany nie wołają {@code FacesContext.getCurrentInstance()} same, tylko dostają tę klasę
 * od Springa. W testach jednostkowych, gdzie nie ma działającego JSF, podstawiamy zamiast
 * niej atrapę (mock).
 *
 * @author Wojciech Zaręba
 */
@Component
public class Nawigacja {

	/**
	 * Wynik nawigacji, który przekierowuje przeglądarkę na bieżącą stronę (wzorzec
	 * Post/Redirect/Get). Strona wczytuje się wtedy od nowa, razem z akcjami
	 * {@code f:viewAction}, więc tabele pokazują świeże dane. Komunikaty z bieżącego
	 * żądania przechodzą przez przekierowanie dzięki {@code Flash.setKeepMessages(true)}.
	 * Po restarcie Tomcata Mojarra raz loguje błąd JSF1094, bo przeglądarka odsyła ciasteczko
	 * Flash zaszyfrowane kluczem losowanym przy poprzednim starcie; jest to nieszkodliwe,
	 * bo dane Flash i tak giną przy restarcie, a ciasteczko zostaje od razu wymienione.
	 *
	 * @return wynik nawigacji dla metody akcji, np. {@code /pokoj.xhtml?faces-redirect=true}
	 */
	public String odswiezStrone() {
		FacesContext kontekst = FacesContext.getCurrentInstance();
		kontekst.getExternalContext().getFlash().setKeepMessages(true);
		return kontekst.getViewRoot().getViewId() + "?faces-redirect=true";
	}
}
