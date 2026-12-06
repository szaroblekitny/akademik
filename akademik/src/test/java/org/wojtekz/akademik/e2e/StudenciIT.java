package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Locator;

/**
 * Testy E2E strony studentów: dodawanie i edycja wiersza tabeli.
 */
class StudenciIT extends PodstawaE2E {

	private static final String TABELA = "form:studentTab";
	private static final int KOLUMNA_NAZWISKA = 3;

	@BeforeEach
	void przygotuj() {
		zaimportuj();
		otworz("student.xhtml");
	}

	@Test
	void testDodaniaStudenta() {
		element("form:imie").fill("Anna");
		element("form:nazwisko").fill("Nowak");
		element("form:plec").getByText("Kobieta").click();
		element("form:zapisz").click();

		assertThat(komunikaty("form:msgs")).containsText("Nowy student");
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Nowak")).hasCount(1);
	}

	@Test
	void testEdycjiNazwiska() {
		Locator wiersz = wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur");
		wiersz.locator("[id$=':edycja'] .ui-row-editor-pencil").click();
		wiersz.locator("[id$=':nazwiskoEdycja']").fill("Kapturowa");
		wiersz.locator("[id$=':edycja'] .ui-row-editor-check").click();

		assertThat(komunikaty("form:msgs")).containsText("nazwisko=Kapturowa");
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kapturowa")).hasCount(1);
	}

	@Test
	void testPustegoNazwiskaPrzyEdycji() {
		Locator wiersz = wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur");
		wiersz.locator("[id$=':edycja'] .ui-row-editor-pencil").click();
		wiersz.locator("[id$=':nazwiskoEdycja']").fill("");
		wiersz.locator("[id$=':edycja'] .ui-row-editor-check").click();

		assertThat(komunikaty("form:msgs")).containsText("Podaj nazwisko studenta");
	}
}
