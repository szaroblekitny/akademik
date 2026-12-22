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
	 * Nieudany import nie kasuje danych. Numer pokoju ze spacjami na brzegach przechodzi
	 * przez schemat XSD (typ {@code xs:token} zwija białe znaki), ale encja odrzuca go
	 * dopiero przy zapisie, już po skasowaniu starych danych, więc dane zostają tylko
	 * wtedy, gdy wycofanie transakcji cofa też skasowanie. Test czeka na odpowiedź
	 * na wysłanie pliku, bez względu na to, jaką stronę ona pokazuje.
	 *
	 * @param katalog katalog tymczasowy na zepsuty plik
	 * @throws IOException gdy nie da się zapisać pliku
	 */
	@Test
	void testNieudanyImportZostawiaDane(@TempDir Path katalog) throws IOException {
		zaimportuj();
		Path zepsuty = katalog.resolve("zepsuty.xml");
		String tresc = Files.readString(PRZYKLAD).replace("numer=\"101\"", "numer=\"  101  \"");
		Files.writeString(zepsuty, tresc);

		otworz("akademik.xhtml");
		FileChooser okno = strona.waitForFileChooser(() -> element("menu:import").click());
		okno.setFiles(zepsuty);
		strona.waitForResponse(odpowiedz -> "POST".equals(odpowiedz.request().method()),
				() -> element("importForm:importTak").click());

		otworz("akademik.xhtml");
		List<String> plcie = strona.locator("[id='form:studentTab_data'] > tr > td:nth-child(4) .ui-cell-editor-output").allTextContents();
		Assertions.assertEquals(7, plcie.size(), "Studenci po nieudanym imporcie: " + plcie);
	}
}
