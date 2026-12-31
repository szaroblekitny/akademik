package org.wojtekz.akademik.service;

/**
 * Ktoś zapisał pokój o tym samym numerze między sprawdzeniem numeru a zapisem.
 * <p>
 * To błąd w danych, który użytkownik może poprawić, ale inaczej niż zwykle nie wraca
 * w {@link WynikZapisu}: po błędzie z bazy transakcji nie da się już zatwierdzić, a wyjątek
 * ją wycofuje. Treść wyjątku to gotowy komunikat dla użytkownika.
 */
public class ZajetyNumerException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	/**
	 * @param komunikat komunikat dla użytkownika, ten sam co przy zwykłym powtórzeniu numeru
	 * @param przyczyna błąd ograniczenia z bazy
	 */
	public ZajetyNumerException(String komunikat, Throwable przyczyna) {
		super(komunikat, przyczyna);
	}
}
