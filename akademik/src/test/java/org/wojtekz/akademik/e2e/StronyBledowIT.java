package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * Testy E2E stron błędów: użytkownik widzi zrozumiały tekst i numer błędu, a szczegóły
 * techniczne są w logu aplikacji.
 */
class StronyBledowIT extends PodstawaE2E {

	/** Log aplikacji w Tomcacie, którego na czas testów stawia Cargo. */
	private static final Path LOG_APLIKACJI = Path.of("target/tomcat-e2e/logs/akademik.log");

	/** Więcej niż 15 stron, które Mojarra domyślnie pamięta w sesji. */
	private static final int OTWARC_PONAD_LIMIT = 20;

	/**
	 * Błąd wywołuje import pokoju o numerze {@code BLAD}, którego nie przyjmuje baza testów E2E
	 * ({@code src/main/sql/ograniczenie_e2e.sql}). Treść wyjątku ma wtedy polecenie SQL i nazwę
	 * ograniczenia. Sprawdzamy tylko opis dla użytkownika: aplikacja działa w trybie Development,
	 * więc pod opisem jest jeszcze stos wywołań.
	 *
	 * @param katalog katalog tymczasowy na zepsuty plik
	 * @throws IOException gdy nie da się zapisać pliku albo odczytać logu
	 */
	@Test
	void testNumeruBledu(@TempDir Path katalog) throws IOException {
		String tresc = Files.readString(PRZYKLAD).replace("numer=\"101\"", "numer=\"BLAD\"");
		wyslijPlik(Files.writeString(katalog.resolve("zepsuty.xml"), tresc));

		assertThat(naglowek("Niespodziewany błąd")).isVisible();
		assertThat(element("opisBledu")).containsText("Nie udało się wykonać tej operacji.");
		assertThat(element("opisBledu")).not().containsText(Pattern.compile("insert|constraint|Exception|pokoj_"));
		assertThat(element("numerBledu")).hasText(Pattern.compile("^[0-9A-F]{8}$"));

		String numer = element("numerBledu").textContent();
		Assertions.assertTrue(Files.readString(LOG_APLIKACJI).contains("Błąd nr " + numer),
				"W logu aplikacji nie ma błędu nr " + numer);
	}

	/** Strona błędu otwarta wprost z adresu nie pokazuje pustego numeru. */
	@Test
	void testStronyBleduBezBledu() {
		otworz("errors.xhtml");

		assertThat(naglowek("Niespodziewany błąd")).isVisible();
		assertThat(element("numerBledu")).hasCount(0);
	}

	/**
	 * JSF pamięta w sesji stan najwyżej 15 ostatnio otwartych stron. Gdy użytkownik wróci do
	 * starszej karty i coś w niej kliknie, operacja się nie wykonuje, a strona mówi po polsku,
	 * co się stało i co zrobić.
	 */
	@Test
	void testStronyWygaslej() {
		otworz("akademik.xhtml");
		Page nowsza = nowaKarta("pokoj.xhtml");
		for (int otwarcie = 0; otwarcie < OTWARC_PONAD_LIMIT; otwarcie++) {
			nowsza.reload();
		}

		element("menu:kwaterowanie").click();
		element("kwaterowanie:tak").click();

		assertThat(naglowek("Strona wygasła")).isVisible();
		assertThat(element("opisBledu")).containsText("Otwórz stronę ponownie z menu");
		assertThat(strona.getByText("Message:")).hasCount(0);
	}

	private Locator naglowek(String tekst) {
		return strona.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName(tekst));
	}
}
