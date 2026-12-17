package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.microsoft.playwright.Locator;

/**
 * Testy E2E menu z lewej strony: jest na każdej stronie, wyróżnia bieżącą stronę i prowadzi
 * do pozostałych. Menu zastępuje przyciski nawigacji ze strony głównej i przycisk
 * „Do strony głównej” w stopce. Stroną główną jest strona studentów. Pozycje „Nowy student”
 * i „Nowy pokój” nie prowadzą do strony, tylko otwierają okienko.
 */
class MenuIT extends PodstawaE2E {

	private static final String[] POZYCJE = {
		"Studenci", "Nowy student", "Pokoje", "Nowy pokój", "Import", "Eksport", "Kwaterowanie"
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
		"import.xhtml, menu:import",
		"eksport.xhtml, menu:eksport",
		"kwateruj.xhtml, menu:kwaterowanie"
	})
	void testMenuNaStronie(String plik, String biezaca) {
		otworz(plik);

		Locator pozycje = element("menu").locator(".ui-menuitem-link");
		assertThat(pozycje).hasText(POZYCJE);
		assertThat(element("menu").locator(".biezacaStrona")).hasCount(1);
		assertThat(element(biezaca)).hasClass(Pattern.compile("\\bbiezacaStrona\\b"));
		assertThat(strona.getByText("Do strony głównej")).hasCount(0);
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
