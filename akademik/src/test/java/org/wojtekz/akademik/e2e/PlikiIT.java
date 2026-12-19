package org.wojtekz.akademik.e2e;

import java.io.IOException;
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Download;

/**
 * Testy E2E plików do pobrania z menu szablonu: eksportu danych oraz raportów XML i HTML.
 */
class PlikiIT extends PodstawaE2E {

	@BeforeEach
	void przygotuj() {
		zaimportuj();
	}

	@Test
	void testEksportu() throws IOException {
		otworz("pokoj.xhtml");

		Download plik = strona.waitForDownload(() -> element("menu:eksport").click());

		Assertions.assertEquals("akademik.xml", plik.suggestedFilename());
		Assertions.assertTrue(Files.readString(plik.path()).contains("numer=\"101\""),
				"Eksport powinien zawierać pokój 101");
	}

	@Test
	void testRaportuXml() throws IOException {
		otworz("akademik.xhtml");

		Download plik = strona.waitForDownload(() -> element("menu:raportXml").click());

		Assertions.assertEquals("raport-kwaterunku.xml", plik.suggestedFilename());
		Assertions.assertTrue(Files.readString(plik.path()).contains("101"), "Raport powinien zawierać pokój 101");
	}

	@Test
	void testRaportuHtml() throws IOException {
		otworz("akademik.xhtml");

		Download plik = strona.waitForDownload(() -> element("menu:raportHtml").click());

		Assertions.assertEquals("raport-kwaterunku.html", plik.suggestedFilename());
		Assertions.assertTrue(Files.readString(plik.path()).contains("101"), "Raport powinien zawierać pokój 101");
	}
}
