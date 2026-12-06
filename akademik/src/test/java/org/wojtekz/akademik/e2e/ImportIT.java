package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Test E2E importu danych z pliku.
 */
class ImportIT extends PodstawaE2E {

	@Test
	void testImportuPrzykladu() {
		zaimportuj();

		assertThat(komunikaty("importmess")).containsText("Plik przyklad.xml: wczytano pokoi 4, studentów 7");
	}
}
