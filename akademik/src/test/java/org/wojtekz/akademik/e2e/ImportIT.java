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

		assertThat(komunikaty("importmess")).containsText("Plik przyklad.xml: wczytano pokoi 4, studentów 7");
	}

	/**
	 * Płeć przechodzi przez zapis do bazy i odczyt z niej bez zmian: przykład ma 2 kobiety
	 * i 5 mężczyzn, a strona główna pokazuje płeć w czwartej kolumnie.
	 */
	@Test
	void testPlciPoImporcie() {
		zaimportuj();
		otworz("akademik.xhtml");

		List<String> plcie = strona.locator("[id='kwaterunek_data'] > tr > td:nth-child(4)").allTextContents();

		Assertions.assertEquals(2, plcie.stream().filter("KOBIETA"::equals).count(), "Kobiety: " + plcie);
		Assertions.assertEquals(5, plcie.stream().filter("MEZCZYZNA"::equals).count(), "Mężczyźni: " + plcie);
	}
}
