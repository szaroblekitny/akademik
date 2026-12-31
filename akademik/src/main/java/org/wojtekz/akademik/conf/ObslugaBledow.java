package org.wojtekz.akademik.conf;

import java.io.IOException;
import java.util.concurrent.ThreadLocalRandom;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.primefaces.application.exceptionhandler.ExceptionInfo;
import org.primefaces.application.exceptionhandler.PrimeExceptionHandler;

import jakarta.faces.application.ViewExpiredException;
import jakarta.faces.context.ExceptionHandler;

/**
 * Obsługa wyjątków, których nie złapał żaden bean, czyli grubych błędów: użytkownik widzi
 * zrozumiały tekst i numer, a administrator pod tym numerem znajduje w logu aplikacji treść
 * wyjątku i stos wywołań.
 * <p>
 * Całą drogę wyjątku prowadzi klasa z PrimeFaces: wyjmuje go z kolejki JSF, zapisuje w sesji
 * opis dla strony i przekierowuje na stronę błędu wybraną w {@code web.xml}. Tu zmieniają się
 * dwa kroki: opis dostaje numer ({@link OpisBledu}), a wpis idzie do Log4j, czyli do
 * {@code akademik.log}. PrimeFaces pisze przez {@code java.util.logging}, a to trafia tylko do
 * logów Tomcata.
 * <p>
 * Każde żądanie ma własny obiekt tej klasy ({@link FabrykaObslugiBledow}), a obsługuje on
 * najwyżej jeden wyjątek: najpierw tworzy opis, potem wpis w logu. Dlatego numer może czekać
 * między tymi krokami w zwykłym polu.
 */
public class ObslugaBledow extends PrimeExceptionHandler {
	private static final Logger logg = LogManager.getLogger();

	private String numer;

	/**
	 * @param opakowana obsługa błędów z JSF
	 */
	public ObslugaBledow(ExceptionHandler opakowana) {
		super(opakowana);
	}

	/**
	 * Nadaje błędowi numer i tworzy opis dla strony.
	 *
	 * @param wyjatek przyczyna błędu, wyjęta z wyjątków opakowujących JSF
	 * @return opis z PrimeFaces uzupełniony o numer
	 * @throws IOException gdy nie da się wypisać stosu wywołań
	 */
	@Override
	protected OpisBledu createExceptionInfo(Throwable wyjatek) throws IOException {
		numer = nowyNumer();
		ExceptionInfo zPrimeFaces = super.createExceptionInfo(wyjatek);
		OpisBledu opis = new OpisBledu(numer);
		opis.setException(zPrimeFaces.getException());
		opis.setMessage(zPrimeFaces.getMessage());
		opis.setType(zPrimeFaces.getType());
		opis.setStackTrace(zPrimeFaces.getStackTrace());
		opis.setFormattedStackTrace(zPrimeFaces.getFormattedStackTrace());
		opis.setTimestamp(zPrimeFaces.getTimestamp());
		opis.setFormattedTimestamp(zPrimeFaces.getFormattedTimestamp());
		return opis;
	}

	/**
	 * Zapisuje błąd w logu pod numerem ze strony. Wygasła strona to nie awaria: JSF pamięta
	 * w sesji tylko kilkanaście ostatnio otwartych stron, więc starsza karta przestaje działać.
	 * Wystarczy informacja bez stosu wywołań.
	 *
	 * @param wyjatek ten sam wyjątek, dla którego powstał opis
	 */
	@Override
	protected void logException(Throwable wyjatek) {
		if (wyjatek instanceof ViewExpiredException wygasla) {
			logg.info("-----> Wygasła strona {}", wygasla.getViewId());
			return;
		}
		logg.error("-----> Błąd nr {}", numer, wyjatek);
	}

	/**
	 * Numer losowy, a nie kolejny, bo licznik po restarcie Tomcata zaczynałby od nowa
	 * i numery w logu by się powtarzały.
	 *
	 * @return osiem cyfr szesnastkowych, np. {@code 7F3A91C2}
	 */
	private static String nowyNumer() {
		return String.format("%08X", ThreadLocalRandom.current().nextInt());
	}
}
