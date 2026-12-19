package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy E2E kwaterowania i opróżniania akademika z menu szablonu: wynik w tabelach,
 * potwierdzenie kwaterowania i opróżnienia oraz komunikaty pokazane raz, w dymkach szablonu.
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

		element("menu:oproznienie").click();
		element("oproznienie:tak").click();
		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("Akademik opróżniony");

		List<String> pokojePoOproznieniu = pokojeNaStronieGlownej();
		Assertions.assertEquals(7, pokojePoOproznieniu.size(), "Na stronie głównej powinno być 7 studentów");
		Assertions.assertTrue(pokojePoOproznieniu.stream().allMatch(String::isBlank),
				"Nikt nie powinien mieć pokoju: " + pokojePoOproznieniu);
	}

	/** Po kwaterowaniu z menu tabela na bieżącej stronie od razu pokazuje pokoje. */
	@Test
	void testTabeliPoKwaterowaniu() {
		zaimportuj();
		zakwateruj();

		List<String> pokoje = pokojeWTabeliStudentow();
		Assertions.assertEquals(7, pokoje.size(), "W tabeli powinno być 7 studentów");
		Assertions.assertTrue(pokoje.stream().noneMatch(String::isBlank), "Każdy student powinien mieć pokój: " + pokoje);
	}

	/** Opróżnienia nie da się cofnąć, więc „Nie” w okienku potwierdzenia zostawia kwaterunek. */
	@Test
	void testRezygnacjiZOproznienia() {
		zaimportuj();
		zakwateruj();

		element("menu:oproznienie").click();
		element("oproznienie:nie").click();

		List<String> pokoje = pokojeNaStronieGlownej();
		Assertions.assertTrue(pokoje.stream().noneMatch(String::isBlank), "Kwaterunek powinien zostać: " + pokoje);
	}

	/**
	 * Kwaterowanie zastępuje dotychczasowy kwaterunek, więc „Nie” w okienku potwierdzenia
	 * nie kwateruje nikogo.
	 */
	@Test
	void testRezygnacjiZKwaterowania() {
		zaimportuj();

		element("menu:kwaterowanie").click();
		element("kwaterowanie:nie").click();

		List<String> pokoje = pokojeNaStronieGlownej();
		Assertions.assertEquals(7, pokoje.size(), "Na stronie głównej powinno być 7 studentów");
		Assertions.assertTrue(pokoje.stream().allMatch(String::isBlank), "Nikt nie powinien mieć pokoju: " + pokoje);
	}

	/** Komunikat o udanym kwaterowaniu jest na stronie dokładnie raz, w dymku szablonu. */
	@Test
	void testJednegoKomunikatuKwaterowania() {
		zaimportuj();
		zakwateruj();

		assertThat(strona.getByText("Kwaterowanie udane")).hasCount(1);
	}

	/**
	 * Po usunięciu pokoju 104 zostaje 6 miejsc dla 7 studentów, więc kwaterowanie kończy się
	 * błędem. Kwaterowanie ze strony Pokoje wraca na nią, błąd pokazuje dymek szablonu,
	 * a okienka dodawania go nie powtarzają.
	 */
	@Test
	void testNieudanegoKwaterowaniaPozaOkienkami() {
		zaimportuj();
		otworz("pokoj.xhtml");
		wiersze("form:pokojTab", 2, "104").locator("[id$=':usun']").click();
		element("form:usunTak").click();
		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("Usunięto pokój 104");

		element("menu:kwaterowanie").click();
		element("kwaterowanie:tak").click();

		assertThat(komunikaty(DYMEK_BLEDOW)).containsText("Bez miejsca");
		assertThat(strona).hasURL(Pattern.compile("pokoj\\.xhtml"));
		assertThat(element("nowyPokoj:bledy").getByText("Bez miejsca")).hasCount(0);
		assertThat(element("nowyStudent:bledy").getByText("Bez miejsca")).hasCount(0);
	}
}
