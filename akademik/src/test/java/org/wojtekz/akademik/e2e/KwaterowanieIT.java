package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy E2E kwaterowania i opróżniania akademika, z wynikiem na stronie głównej, oraz
 * komunikatów kwaterowania, których nie mogą powtarzać okienka dodawania z szablonu.
 */
class KwaterowanieIT extends PodstawaE2E {

	/** W przykładzie jest 10 miejsc dla 7 studentów, więc każdy dostaje pokój. */
	@Test
	void testKwaterowaniaIOproznienia() {
		zaimportuj();
		zakwateruj();

		List<String> pokojePoKwaterowaniu = pokojeNaStronieGlownej();
		Assertions.assertEquals(7, pokojePoKwaterowaniu.size(), "Na stronie głównej powinno być 7 studentów");
		Assertions.assertTrue(pokojePoKwaterowaniu.stream().noneMatch(String::isBlank),
				"Każdy student powinien mieć pokój: " + pokojePoKwaterowaniu);

		otworz("kwateruj.xhtml");
		element("kwaterowanie:oproznij").click();
		assertThat(komunikaty("kwaterowanie:kwamsgs")).containsText("Akademik opróżniony");

		List<String> pokojePoOproznieniu = pokojeNaStronieGlownej();
		Assertions.assertEquals(7, pokojePoOproznieniu.size(), "Na stronie głównej powinno być 7 studentów");
		Assertions.assertTrue(pokojePoOproznieniu.stream().allMatch(String::isBlank),
				"Nikt nie powinien mieć pokoju: " + pokojePoOproznieniu);
	}

	/**
	 * Kwaterowanie przeładowuje całą stronę, a razem z nią okienka szablonu. Komunikat
	 * o udanym kwaterowaniu pokazuje strona, a nie powtarza go dymek okienek.
	 */
	@Test
	void testUdanegoKwaterowaniaPozaOkienkami() {
		zaimportuj();
		zakwateruj();

		assertThat(komunikaty("okienkamsgs").getByText("Kwaterowanie udane")).hasCount(0);
	}

	/**
	 * Po usunięciu pokoju 104 zostaje 6 miejsc dla 7 studentów, więc kwaterowanie kończy się
	 * błędem. Pokazuje go strona; okienka dodawania go nie powtarzają.
	 */
	@Test
	void testNieudanegoKwaterowaniaPozaOkienkami() {
		zaimportuj();
		otworz("pokoj.xhtml");
		wiersze("form:pokojTab", 2, "104").locator("[id$=':usun']").click();
		element("form:usunTak").click();
		assertThat(komunikaty("form:msgs")).containsText("Usunięto pokój 104");

		otworz("kwateruj.xhtml");
		element("kwaterowanie:zakwateruj").click();

		assertThat(komunikaty("kwaterowanie:kwamsgs")).containsText("Bez miejsca");
		assertThat(element("nowyPokoj:bledy").getByText("Bez miejsca")).hasCount(0);
		assertThat(element("nowyStudent:bledy").getByText("Bez miejsca")).hasCount(0);
	}
}
