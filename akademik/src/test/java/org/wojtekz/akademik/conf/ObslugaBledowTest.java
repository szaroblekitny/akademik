package org.wojtekz.akademik.conf;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.wojtekz.akademik.util.ZapisLogu;

import jakarta.faces.application.ViewExpiredException;
import jakarta.faces.context.ExceptionHandler;
import jakarta.faces.context.ExceptionHandlerFactory;

/**
 * Numer błędu na stronie i w logu. Przejście na stronę błędu robi PrimeFaces i wymaga
 * działającego JSF, więc sprawdza je test E2E ({@code StronyBledowIT}).
 */
class ObslugaBledowTest {

	private static final String TRESC = "could not execute statement [insert into pokoj]";

	private final ObslugaBledow obsluga = new ObslugaBledow(Mockito.mock(ExceptionHandler.class));

	private ZapisLogu zapisLogu;

	@BeforeEach
	void podepnijLog() {
		zapisLogu = ZapisLogu.podepnij(ObslugaBledow.class);
	}

	@AfterEach
	void odepnijLog() {
		zapisLogu.close();
	}

	/** Po to jest numer: z tym ze strony administrator znajduje w logu ten sam błąd. */
	@Test
	void testTegoSamegoNumeruNaStronieIWLogu() throws IOException {
		IllegalStateException wyjatek = new IllegalStateException(TRESC);

		String numer = obsluga.createExceptionInfo(wyjatek).getNumer();
		obsluga.logException(wyjatek);

		Assertions.assertTrue(numer.matches("[0-9A-F]{8}"), "----> numer: " + numer);
		Assertions.assertEquals(List.of("ERROR -----> Błąd nr " + numer), zapisLogu.wpisy());
	}

	/** Dwa błędy, nawet takie same, mają różne numery. */
	@Test
	void testRoznychNumerow() throws IOException {
		IllegalStateException wyjatek = new IllegalStateException(TRESC);

		Assertions.assertNotEquals(obsluga.createExceptionInfo(wyjatek).getNumer(),
				obsluga.createExceptionInfo(wyjatek).getNumer());
	}

	/** Strona błędu dalej dostaje z PrimeFaces czas, a w trybie Development także stos wywołań. */
	@Test
	void testDanychZPrimeFaces() throws IOException {
		IllegalStateException wyjatek = new IllegalStateException(TRESC);

		OpisBledu opis = obsluga.createExceptionInfo(wyjatek);

		Assertions.assertAll(
				() -> Assertions.assertSame(wyjatek, opis.getException()),
				() -> Assertions.assertEquals(TRESC, opis.getMessage()),
				() -> Assertions.assertEquals(IllegalStateException.class.getName(), opis.getType()),
				() -> Assertions.assertArrayEquals(wyjatek.getStackTrace(), opis.getStackTrace()),
				() -> Assertions.assertNotNull(opis.getTimestamp()),
				() -> Assertions.assertNotNull(opis.getFormattedTimestamp()),
				() -> Assertions.assertNotNull(opis.getFormattedStackTrace()));
	}

	/** Wygasła strona to nie awaria: w logu zwykła informacja, bez numeru i stosu wywołań. */
	@Test
	void testWygaslejStrony() throws IOException {
		ViewExpiredException wyjatek = new ViewExpiredException("View could not be restored", "/pokoj.xhtml");

		obsluga.createExceptionInfo(wyjatek);
		obsluga.logException(wyjatek);

		Assertions.assertEquals(List.of("INFO -----> Wygasła strona /pokoj.xhtml"), zapisLogu.wpisy());
	}

	/** JSF dostaje z fabryki naszą obsługę błędów, a nie tę z PrimeFaces. */
	@Test
	void testFabryki() {
		ExceptionHandlerFactory fabrykaJsf = Mockito.mock(ExceptionHandlerFactory.class);

		Assertions.assertInstanceOf(ObslugaBledow.class,
				new FabrykaObslugiBledow(fabrykaJsf).getExceptionHandler());
	}
}
