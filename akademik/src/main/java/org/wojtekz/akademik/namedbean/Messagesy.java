package org.wojtekz.akademik.namedbean;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.application.FacesMessage.Severity;
import jakarta.faces.context.FacesContext;

import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Component;

/**
 * Dodaje komunikaty JSF ({@link FacesMessage}) do bieżącego {@link FacesContext}.
 * <p>
 * Beany nie wołają {@code FacesContext.getCurrentInstance()} same, tylko dostają tę klasę
 * od Springa. W testach jednostkowych, gdzie nie ma działającego JSF, podstawiamy zamiast
 * niej atrapę (mock) i sprawdzamy, jakie komunikaty bean chciał pokazać.
 *
 * @author Wojciech Zaręba
 *
 */
@Component
public class Messagesy {

	/** Zapis albo usunięcie rekordu, który ktoś inny zmienił lub usunął po wczytaniu strony. */
	public static final String ZMIENIONE_DANE = "Ktoś w międzyczasie zmienił lub usunął te dane."
			+ " Sprawdź je i spróbuj ponownie.";

	/** Baza przerwała czekanie na dane, które ktoś inny właśnie zapisuje. */
	public static final String BLOKADA = "Ktoś właśnie zmienia te dane. Spróbuj ponownie za chwilę.";

	/**
	 * Komunikat dla operacji na jednym rekordzie, która weszła w konflikt z cudzą pracą.
	 *
	 * @param konflikt wyjątek z usługi: {@link PessimisticLockingFailureException} oznacza cudzą
	 *        blokadę albo zakleszczenie, każdy inny niezgodność wersji
	 * @return {@link #BLOKADA} albo {@link #ZMIENIONE_DANE}
	 */
	public static String opisKonfliktu(ConcurrencyFailureException konflikt) {
		return konflikt instanceof PessimisticLockingFailureException ? BLOKADA : ZMIENIONE_DANE;
	}

	/**
	 * Komunikat dla operacji na wszystkich danych naraz (kwaterowanie, opróżnianie, import),
	 * która weszła w konflikt z cudzą pracą. Mówi też, że nic się nie zapisało.
	 *
	 * @param konflikt wyjątek z usługi, jak w {@link #opisKonfliktu(ConcurrencyFailureException)}
	 * @param skutek co się nie udało, pełnym zdaniem bez kropki
	 * @return komunikat dla użytkownika
	 */
	public static String opisKonfliktu(ConcurrencyFailureException konflikt, String skutek) {
		return konflikt instanceof PessimisticLockingFailureException
				? skutek + ". " + BLOKADA
				: "Ktoś w międzyczasie zmienił dane. " + skutek + ", spróbuj ponownie.";
	}

	/**
	 * Tu dodajemy komunikat i tytuł, a on ma być wyświetlony na stronce JSF.
	 * Można podać ważność komunikatu i id obiektu na stronce.
	 * 
	 * @param severity waga komunikatu FacesMessage: SEVERITY_INFO, SEVERITY_WARN, SEVERITY_ERROR, SEVERITY_FATAL
	 * @param title tytuł komunikatu
	 * @param message detale
	 * @param clientId identyfikator nadawcy na stronce (id taga)
	 */
	public void addMessage(Severity severity, String title, String message, String clientId) {
		FacesMessage msg = new FacesMessage(severity, title, message);
		FacesContext.getCurrentInstance().addMessage(clientId, msg);
	}
	
	/**
	 * Komunikat, tytuł i id klienta, SEVERITY_INFO.
	 * 
	 * @param title tytuł komunikatu
	 * @param message detale
	 * @param clientId identyfikator nadawcy na stronce (id taga)
	 */
	public void addMessage(String title, String message, String clientId) {
		addMessage(FacesMessage.SEVERITY_INFO, title, message, clientId);
	}
	
	/**
	 * Komunikat i tytuł bez id klienta, SEVERITY_INFO.
	 * 
	 * @param title tytuł komunikatu
	 * @param message detale
	 */
	public void addMessage(String title, String message) {
		addMessage(title, message, null);
	}

	/**
	 * Oznacza bieżące żądanie jako nieudane, tak jak robi to JSF przy błędzie walidacji
	 * pola. Strona dostaje wtedy {@code args.validationFailed}, więc może na przykład
	 * nie zamykać okienka, gdy bean znalazł błąd w danych.
	 */
	public void oznaczNiepowodzenie() {
		FacesContext.getCurrentInstance().validationFailed();
	}
}
