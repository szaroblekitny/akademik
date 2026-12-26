package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.microsoft.playwright.FileChooser;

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

	/**
	 * Białe znaki na brzegach i wcięcia nie są częścią danych: plik wczytuje się,
	 * a tabele pokazują czysty numer pokoju i czyste nazwisko.
	 *
	 * @param katalog katalog tymczasowy na zmieniony plik
	 * @throws IOException gdy nie da się zapisać pliku
	 */
	@Test
	void testImportuZBialymiZnakami(@TempDir Path katalog) throws IOException {
		String tresc = Files.readString(PRZYKLAD).replace("numer=\"101\"", "numer=\"  101  \"")
				.replace("<nazwisko>Kaptur</nazwisko>", "<nazwisko>\n    Kaptur\n  </nazwisko>");
		wyslijPlik(Files.writeString(katalog.resolve("spacje.xml"), tresc));

		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("Plik spacje.xml: wczytano pokoi 4, studentów 7");
		assertThat(wiersze("form:studentTab", 3, "Kaptur")).hasCount(1);
		otworz("pokoj.xhtml");
		assertThat(wiersze("form:pokojTab", 2, "101")).hasCount(1);
	}

	/**
	 * Nieudany import nie kasuje danych. Pokój o numerze {@code BLAD} jest poprawny dla
	 * aplikacji, ale baza testów E2E ma ograniczenie, które go odrzuca
	 * ({@code src/main/sql/ograniczenie_e2e.sql}). Zapis pada więc już po skasowaniu starych
	 * danych i dane zostają tylko wtedy, gdy wycofanie transakcji cofa też skasowanie.
	 * Strona błędu potwierdza, że import naprawdę się nie udał.
	 *
	 * @param katalog katalog tymczasowy na zepsuty plik
	 * @throws IOException gdy nie da się zapisać pliku
	 */
	@Test
	void testNieudanyImportZostawiaDane(@TempDir Path katalog) throws IOException {
		zaimportuj();
		Path zepsuty = katalog.resolve("zepsuty.xml");
		String tresc = Files.readString(PRZYKLAD).replace("numer=\"101\"", "numer=\"BLAD\"");
		Files.writeString(zepsuty, tresc);

		wyslijPlik(zepsuty);
		assertThat(strona.getByText("Błędny błąd")).isVisible();

		otworz("akademik.xhtml");
		List<String> plcie = strona.locator("[id='form:studentTab_data'] > tr > td:nth-child(4) .ui-cell-editor-output").allTextContents();
		Assertions.assertEquals(7, plcie.size(), "Studenci po nieudanym imporcie: " + plcie);
	}

	/** Wysyła plik pozycją „Import” w menu i potwierdza; wynik sprawdza test. */
	private void wyslijPlik(Path plik) {
		otworz("akademik.xhtml");
		FileChooser okno = strona.waitForFileChooser(() -> element("menu:import").click());
		okno.setFiles(plik);
		element("importForm:importTak").click();
	}
}
