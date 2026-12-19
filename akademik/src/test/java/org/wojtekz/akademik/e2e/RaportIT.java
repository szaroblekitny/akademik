package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Locator;

/**
 * Testy E2E strony raportu kwaterunku: tabela pokoi z mieszkańcami, studenci bez pokoju
 * i podsumowanie, w wyglądzie aplikacji i z menu szablonu.
 */
class RaportIT extends PodstawaE2E {

	/** Po kwaterowaniu każdy ma pokój, więc nie ma sekcji „Bez pokoju”. */
	@Test
	void testRaportuPoKwaterowaniu() {
		zaimportuj();
		zakwateruj();

		otworz("raport.xhtml");

		Locator wiersze = element("raport:pokoje_data").locator(":scope > tr");
		assertThat(wiersze).hasCount(4);
		assertThat(wiersze.nth(0).locator("td").nth(0)).hasText("101");
		assertThat(element("raport:pokoje")).containsText("Janina Kaptur");
		assertThat(element("raport:stan")).containsText("Stan na");
		assertThat(element("raport:podsumowanie")).hasText("Wszyscy studenci są zakwaterowani (7).");
		assertThat(element("raport:liczby")).hasText("Pokoi: 4, miejsc: 10.");
		assertThat(element("raport:bezPokoju")).hasCount(0);
	}

	/** Bez kwaterowania pokoje są puste, a wszyscy studenci stoją w sekcji „Bez pokoju”. */
	@Test
	void testRaportuBezKwaterowania() {
		zaimportuj();

		otworz("raport.xhtml");

		Locator wiersze = element("raport:pokoje_data").locator(":scope > tr");
		assertThat(wiersze).hasCount(4);
		assertThat(element("raport:pokoje").getByText("pusty")).hasCount(4);
		assertThat(element("raport:bezPokoju").locator("li")).hasCount(7);
		assertThat(element("raport:podsumowanie")).hasText("Zakwaterowano 0 z 7 studentów.");
	}

	/**
	 * Tabela raportu jest tak szeroka, jak jej zawartość: kolumny liczb są wąskie jak ich
	 * etykiety, a mieszkańcy mają więcej miejsca. Bez kwaterowania w kolumnie mieszkańców
	 * stoi tylko krótkie „pusty”, więc jej szerokość wynika ze stylu, a nie z nazwisk.
	 */
	@Test
	void testSzerokosciKolumn() {
		zaimportuj();

		otworz("raport.xhtml");

		Locator naglowki = element("raport:pokoje").locator("thead th");
		double miejsca = naglowki.nth(1).boundingBox().width;
		double mieszkancy = naglowki.nth(3).boundingBox().width;
		Assertions.assertTrue(2 * miejsca <= mieszkancy,
				"Kolumna Miejsca (" + miejsca + " px) powinna być co najmniej dwa razy węższa niż Mieszkańcy ("
						+ mieszkancy + " px)");
		double tabela = element("raport:pokoje").locator("table").boundingBox().width;
		double obszar = strona.locator(".zawartosc").boundingBox().width;
		Assertions.assertTrue(tabela < 0.9 * obszar,
				"Tabela (" + tabela + " px) powinna być węższa niż obszar treści (" + obszar + " px)");
	}

	/** Pozycja „Raport” w menu prowadzi na stronę raportu. */
	@Test
	void testPrzejsciaZMenu() {
		otworz("akademik.xhtml");

		element("menu:raport").click();

		assertThat(strona).hasURL(Pattern.compile("raport\\.xhtml"));
		assertThat(element("raport:pokoje")).isVisible();
	}
}
