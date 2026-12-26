package org.wojtekz.akademik.namedbean;

import jakarta.faces.context.FacesContext;

import org.springframework.stereotype.Component;

/**
 * Nawigacja JSF po działaniach, które zmieniają dane widoczne w tabelach (kwaterowanie,
 * opróżnienie, import) albo pokazują, że są nieaktualne (konflikt przy edycji).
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

	/**
	 * Przekierowuje na bieżącą stronę tak jak {@link #odswiezStrone()}, ale od razu, więc działa
	 * też w metodach, które nie zwracają wyniku nawigacji, np. w reakcji na edycję wiersza.
	 * Po edycji wiersza PrimeFaces odświeża tylko ten jeden wiersz, a gdy lista w bazie jest
	 * inna niż na ekranie, trzeba wczytać od nowa całą tabelę.
	 */
	public void odswiezStroneOdRazu() {
		FacesContext kontekst = FacesContext.getCurrentInstance();
		kontekst.getApplication().getNavigationHandler().handleNavigation(kontekst, null, odswiezStrone());
	}
}
