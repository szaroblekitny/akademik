package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Locator;

/**
 * Testy E2E strony studentów: dodawanie, edycja wiersza tabeli, usuwanie i blokada edycji
 * oraz usuwania zakwaterowanych.
 */
class StudenciIT extends PodstawaE2E {

	private static final String TABELA = "form:studentTab";
	private static final int KOLUMNA_NAZWISKA = 3;
	private static final String OLOWEK_WYSZARZONY = "[id$=':edycjaZablokowana']";
	private static final String KOSZ = "[id$=':usun']";
	private static final String KOSZ_WYSZARZONY = "[id$=':usunZablokowany']";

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

	/**
	 * Zakwaterowanego studenta nie da się edytować: zamiast ołówka ma wyszarzony ołówek
	 * z podpowiedzią. Przy danych z przykładu kwaterowanie mieści wszystkich 7 studentów.
	 */
	@Test
	void testWyszarzonegoOlowkaPrzyZakwaterowanych() {
		zakwateruj();

		otworz("student.xhtml");
		Locator tabela = element(TABELA + "_data");
		assertThat(tabela.locator(".ui-row-editor-pencil")).hasCount(0);
		assertThat(tabela.locator(OLOWEK_WYSZARZONY)).hasCount(7);
		assertThat(tabela.locator(OLOWEK_WYSZARZONY).first())
				.hasAttribute("title", "Student zakwaterowany, najpierw opróżnij akademik");
	}

	/** Po imporcie nikt nie jest zakwaterowany, więc każdego studenta można usunąć. */
	@Test
	void testUsunieciaStudenta() {
		wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur").locator(KOSZ).click();
		element("form:usunTak").click();

		assertThat(komunikaty("form:msgs")).containsText("Usunięto studenta");
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur")).hasCount(0);
	}

	/** Zakwaterowanego studenta nie da się usunąć: zamiast kosza ma wyszarzony kosz z podpowiedzią. */
	@Test
	void testWyszarzonegoKoszaPrzyZakwaterowanych() {
		zakwateruj();

		otworz("student.xhtml");
		Locator tabela = element(TABELA + "_data");
		assertThat(tabela.locator(KOSZ)).hasCount(0);
		assertThat(tabela.locator(KOSZ_WYSZARZONY)).hasCount(7);
		assertThat(tabela.locator(KOSZ_WYSZARZONY).first())
				.hasAttribute("title", "Student zakwaterowany, najpierw opróżnij akademik");
	}
}
