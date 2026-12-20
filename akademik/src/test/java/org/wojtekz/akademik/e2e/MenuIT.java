package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Response;

/**
 * Testy E2E menu z lewej strony: jest na każdej stronie, wyróżnia bieżącą stronę i prowadzi
 * do pozostałych. Menu zastępuje przyciski nawigacji ze strony głównej i przycisk
 * „Do strony głównej” w stopce. Stroną główną jest strona studentów. Pozycje „Nowy student”
 * i „Nowy pokój” nie prowadzą do strony, tylko otwierają okienko; kwaterowanie, opróżnienie,
 * import, eksport i raport XML działają prosto z menu. Pozycje są w trzech grupach:
 * „Akademik”, „Pliki” i „Konto”, a w ostatniej są login zalogowanego użytkownika i „Wyloguj”.
 */
class MenuIT extends PodstawaE2E {

	private static final String[] POZYCJE = {
		"Studenci", "Nowy student", "Pokoje", "Nowy pokój", "Kwaterowanie", "Opróżnienie", "Raport",
		"Import", "Eksport", "Raport XML", UZYTKOWNIK, "Wyloguj"
	};

	/**
	 * Każda strona ma to samo menu, a wyróżniona jest w nim dokładnie jedna pozycja:
	 * ta, która prowadzi do bieżącej strony.
	 *
	 * @param plik strona aplikacji
	 * @param biezaca pełny identyfikator pozycji menu prowadzącej do tej strony
	 */
	@ParameterizedTest(name = "{0}")
	@CsvSource({
		"akademik.xhtml, menu:studenci",
		"pokoj.xhtml, menu:pokoje",
		"raport.xhtml, menu:raport"
	})
	void testMenuNaStronie(String plik, String biezaca) {
		otworz(plik);

		Locator pozycje = element("menu").locator(".ui-menuitem-link");
		assertThat(pozycje).hasText(POZYCJE);
		// nagłówek grupy w p:menu ma w PrimeFaces klasę ui-widget-header
		assertThat(element("menu").locator(".ui-widget-header")).hasText(new String[] {"Akademik", "Pliki", "Konto"});
		assertThat(element("menu").locator(".biezacaStrona")).hasCount(1);
		assertThat(element(biezaca)).hasClass(Pattern.compile("\\bbiezacaStrona\\b"));
		assertThat(strona.getByText("Do strony głównej")).hasCount(0);
	}

	/**
	 * Kwaterowanie, import i eksport są w menu, więc ich dawnych stron już nie ma.
	 *
	 * @param plik dawna strona
	 */
	@ParameterizedTest(name = "{0}")
	@ValueSource(strings = {"kwateruj.xhtml", "import.xhtml", "eksport.xhtml"})
	void testUsunietejStrony(String plik) {
		Response odpowiedz = strona.navigate(ADRES + "faces/" + plik);

		Assertions.assertEquals(404, odpowiedz.status(), "Strona " + plik + " powinna zniknąć");
	}

	/** Pozycja menu przenosi na swoją stronę. */
	@Test
	void testPrzejsciaZMenu() {
		otworz("akademik.xhtml");

		element("menu:pokoje").click();

		assertThat(strona).hasURL(Pattern.compile("pokoj\\.xhtml"));
		assertThat(element("form:pokojTab")).isVisible();
	}
}
