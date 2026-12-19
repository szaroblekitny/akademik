package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy E2E importu danych z pliku.
 */
class ImportIT extends PodstawaE2E {

	@Test
	void testImportuPrzykladu() {
		zaimportuj();

		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("Plik przyklad.xml: wczytano pokoi 4, studentów 7");
	}

	/**
	 * Płeć przechodzi przez zapis do bazy i odczyt z niej bez zmian: przykład ma 2 kobiety
	 * i 5 mężczyzn, a strona główna pokazuje płeć w czwartej kolumnie tabeli studentów.
	 * Komórka ma edytor, który oprócz widocznego tekstu zawiera ukryte pola edycji,
	 * więc liczy się tylko jego widoczna część.
	 */
	@Test
	void testPlciPoImporcie() {
		zaimportuj();
		otworz("akademik.xhtml");

		List<String> plcie = strona.locator("[id='form:studentTab_data'] > tr > td:nth-child(4) .ui-cell-editor-output").allTextContents();

		Assertions.assertEquals(2, plcie.stream().filter("Kobieta"::equals).count(), "Kobiety: " + plcie);
		Assertions.assertEquals(5, plcie.stream().filter("Mężczyzna"::equals).count(), "Mężczyźni: " + plcie);
	}
}
