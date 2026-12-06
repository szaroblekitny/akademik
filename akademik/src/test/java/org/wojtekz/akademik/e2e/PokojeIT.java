package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Testy E2E strony pokoi: dodawanie, powtórzony numer i usuwanie.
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

	private void dodajPokoj(String numer, String miejsca) {
		element("form:numerPok").fill(numer);
		element("form:liczbaMiejsc").fill(miejsca);
		element("form:zapisz").click();
	}
}
