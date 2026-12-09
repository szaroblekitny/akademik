package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Testy E2E strony pokoi: dodawanie, powtórzony numer, usuwanie i edycja tylko pustych pokoi.
 */
class PokojeIT extends PodstawaE2E {

	private static final String TABELA = "form:pokojTab";
	private static final int KOLUMNA_NUMERU = 2;

	@BeforeEach
	void przygotuj() {
		zaimportuj();
		otworz("pokoj.xhtml");
	}

	@Test
	void testDodaniaPokoju() {
		dodajPokoj("105", "2");

		assertThat(komunikaty("form:msgs")).containsText("numerPokoju=105");
		assertThat(wiersze(TABELA, KOLUMNA_NUMERU, "105")).hasCount(1);
	}

	@Test
	void testPowtorzonegoNumeru() {
		dodajPokoj("101", "2");

		assertThat(komunikaty("form:msgs")).containsText("Pokój o numerze 101 już jest");
		assertThat(wiersze(TABELA, KOLUMNA_NUMERU, "101")).hasCount(1);
	}

	/** Po imporcie nikt nie jest zakwaterowany, więc każdy pokój można usunąć. */
	@Test
	void testUsunieciaPokoju() {
		wiersze(TABELA, KOLUMNA_NUMERU, "104").locator("[id$=':usun']").click();
		element("form:usunTak").click();

		assertThat(komunikaty("form:msgs")).containsText("Usunięto pokój 104");
		assertThat(wiersze(TABELA, KOLUMNA_NUMERU, "104")).hasCount(0);
	}

	/**
	 * Zajętego pokoju nie da się edytować: po kwaterowaniu ołówek mają tylko puste pokoje.
	 * Strona sprawdza to na liście mieszkańców każdego pokoju.
	 */
	@Test
	void testOlowkaTylkoPrzyPustychPokojach() {
		zakwateruj();
		Set<String> zajete = new HashSet<>(pokojeNaStronieGlownej());
		Assertions.assertFalse(zajete.isEmpty(), "Po kwaterowaniu część pokoi powinna być zajęta");

		otworz("pokoj.xhtml");
		for (String numer : List.of("101", "102", "103", "104")) {
			int olowkow = zajete.contains(numer) ? 0 : 1;
			assertThat(wiersze(TABELA, KOLUMNA_NUMERU, numer).locator(".ui-row-editor-pencil")).hasCount(olowkow);
		}
	}

	private void dodajPokoj(String numer, String miejsca) {
		element("form:numerPok").fill(numer);
		element("form:liczbaMiejsc").fill(miejsca);
		element("form:zapisz").click();
	}
}
