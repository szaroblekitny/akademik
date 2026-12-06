package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Test E2E kwaterowania i opróżniania akademika, z wynikiem na stronie głównej.
 */
class KwaterowanieIT extends PodstawaE2E {

	/** W przykładzie jest 10 miejsc dla 7 studentów, więc każdy dostaje pokój. */
	@Test
	void testKwaterowaniaIOproznienia() {
		zaimportuj();

		otworz("kwateruj.xhtml");
		element("kwaterowanie:zakwateruj").click();
		assertThat(komunikaty("kwaterowanie:kwamsgs")).containsText("Kwaterowanie udane");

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

	/** Numery pokoi z pierwszej kolumny tabeli kwaterunku, po jednym na studenta. */
	private List<String> pokojeNaStronieGlownej() {
		otworz("akademik.xhtml");
		return strona.locator("[id='kwaterunek_data'] > tr > td:first-child").allTextContents();
	}
}
