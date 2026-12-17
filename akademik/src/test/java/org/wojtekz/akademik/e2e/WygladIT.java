package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.microsoft.playwright.Locator;

/**
 * Testy E2E wyglądu stron, których nie widać w zwykłych scenariuszach: brak zasobów
 * z zewnętrznych serwerów i paski w tabelach.
 */
class WygladIT extends PodstawaE2E {

	/**
	 * Strony nie ładują niczego z Google Fonts: każde wejście na stronę byłoby zapytaniem
	 * do zewnętrznego serwera, a bez internetu czcionki i tak by nie było. Nie ma też
	 * martwych odnośników do {@code akademik.css} poza zasobem ładowanym przez szablon.
	 *
	 * @param plik strona aplikacji
	 */
	@ParameterizedTest(name = "{0}")
	@ValueSource(strings = {
		"akademik.xhtml", "student.xhtml", "pokoj.xhtml", "import.xhtml", "eksport.xhtml", "kwateruj.xhtml"
	})
	void testBezZewnetrznychZasobow(String plik) {
		otworz(plik);

		assertThat(strona.locator("link[href*='fonts.googleapis.com']")).hasCount(0);
		assertThat(strona.locator("link[href='akademik.css']")).hasCount(0);
	}

	/** Co drugi wiersz tabeli ma inne tło, żeby łatwiej było czytać rekordy. */
	@Test
	void testPaskowWTabeli() {
		zaimportuj();
		otworz("pokoj.xhtml");

		Locator wiersze = element("form:pokojTab_data").locator(":scope > tr");
		assertThat(wiersze).hasCount(4);
		Assertions.assertNotEquals(tlo(wiersze.nth(0)), tlo(wiersze.nth(1)),
				"Sąsiednie wiersze tabeli powinny mieć różne tło");
	}

	private static String tlo(Locator wiersz) {
		return (String) wiersz.evaluate("element => getComputedStyle(element).backgroundColor");
	}
}
