package org.wojtekz.akademik.conf;

import org.primefaces.application.exceptionhandler.ExceptionInfo;

/**
 * Opis błędu dla strony {@code errors.xhtml}: to, co zbiera PrimeFaces (czas, treść, stos
 * wywołań), i numer, pod którym ten sam błąd jest w logu aplikacji.
 * <p>
 * Na stronie to {@code #{pfExceptionHandler}}, więc numer daje {@code #{pfExceptionHandler.numer}}.
 */
public class OpisBledu extends ExceptionInfo {
	private static final long serialVersionUID = 1L;

	private final String numer;

	/**
	 * @param numer numer błędu, ten sam co w logu
	 */
	public OpisBledu(String numer) {
		this.numer = numer;
	}

	/** @return numer błędu do odszukania w logu aplikacji */
	public String getNumer() {
		return numer;
	}
}
