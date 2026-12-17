package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Locator;

/**
 * Testy E2E strony pokoi: dodawanie w okienku otwieranym z menu, powtórzony numer, limit miejsc,
 * usuwanie, edycja i usuwanie tylko pustych pokoi i kolejność według numeru.
 */
class PokojeIT extends PodstawaE2E {

	private static final String TABELA = "form:pokojTab";
	private static final int KOLUMNA_NUMERU = 2;
	private static final int KOLUMNA_MIEJSC = 3;
	private static final String LICZBA_MIEJSC = "Liczba miejsc musi wynosić od 1 do 20";
	private static final String OLOWEK_WYSZARZONY = "[id$=':edycjaZablokowana']";
	private static final String KOSZ = "[id$=':usun']";
	private static final String KOSZ_WYSZARZONY = "[id$=':usunZablokowany']";
	private static final String OKNO = "oknoPokoju";
	private static final String BLEDY = "nowyPokoj:bledy";
	private static final String KOMUNIKATY_OKIENEK = "okienkamsgs";

	@BeforeEach
	void przygotuj() {
		zaimportuj();
		otworz("pokoj.xhtml");
	}

	/** Po udanym zapisie okienko się zamyka, a tabela pokazuje nowy pokój. */
	@Test
	void testDodaniaPokoju() {
		dodajPokoj("105", "2");

		assertThat(komunikaty(KOMUNIKATY_OKIENEK)).containsText("numerPokoju=105");
		assertThat(element(OKNO)).isHidden();
		assertThat(wiersze(TABELA, KOLUMNA_NUMERU, "105")).hasCount(1);
	}

	/** Błąd wykryty w beanie zostawia okienko otwarte, z komunikatem w okienku. */
	@Test
	void testPowtorzonegoNumeru() {
		dodajPokoj("101", "2");

		assertThat(element(BLEDY)).containsText("Pokój o numerze 101 już jest");
		assertThat(element(OKNO)).isVisible();
		assertThat(wiersze(TABELA, KOLUMNA_NUMERU, "101")).hasCount(1);
	}

	/** Puste pola sprawdza JSF; okienko też zostaje otwarte. */
	@Test
	void testPustegoNumeruPrzyDodawaniu() {
		dodajPokoj("", "2");

		assertThat(element(BLEDY)).containsText("Podaj numer pokoju");
		assertThat(element(OKNO)).isVisible();
	}

	/** Anulowanie zamyka okienko i czyści pola, więc po ponownym otwarciu nie ma starych wpisów. */
	@Test
	void testAnulowaniaOkienka() {
		element("menu:nowyPokoj").click();
		element("nowyPokoj:numer").fill("105");
		element("nowyPokoj:anuluj").click();
		assertThat(element(OKNO)).isHidden();

		element("menu:nowyPokoj").click();
		assertThat(element(OKNO)).isVisible();
		assertThat(element("nowyPokoj:numer")).hasValue("");
	}

	/** Okienko jest w szablonie, więc pokój da się dodać także z innej strony. */
	@Test
	void testDodaniaPokojuZInnejStrony() {
		otworz("import.xhtml");
		dodajPokoj("105", "2");

		assertThat(komunikaty(KOMUNIKATY_OKIENEK)).containsText("numerPokoju=105");
		otworz("pokoj.xhtml");
		assertThat(wiersze(TABELA, KOLUMNA_NUMERU, "105")).hasCount(1);
	}

	/** Po imporcie nikt nie jest zakwaterowany, więc każdy pokój można usunąć. */
	@Test
	void testUsunieciaPokoju() {
		wiersze(TABELA, KOLUMNA_NUMERU, "104").locator(KOSZ).click();
		element("form:usunTak").click();

		assertThat(komunikaty("form:msgs")).containsText("Usunięto pokój 104");
		assertThat(wiersze(TABELA, KOLUMNA_NUMERU, "104")).hasCount(0);
	}

	/** Więcej miejsc, niż przyjmuje schemat pliku danych, zepsułoby potem eksport. */
	@Test
	void testZaWieluMiejscPrzyDodawaniu() {
		dodajPokoj("105", "25");

		assertThat(element(BLEDY)).containsText(LICZBA_MIEJSC);
		assertThat(element(OKNO)).isVisible();
		assertThat(wiersze(TABELA, KOLUMNA_NUMERU, "105")).hasCount(0);
	}

	/** Po odrzuconej edycji pokój ma w bazie dawną liczbę miejsc (101 ma w przykładzie jedno miejsce). */
	@Test
	void testZaWieluMiejscPrzyEdycji() {
		Locator wiersz = wiersze(TABELA, KOLUMNA_NUMERU, "101");
		wiersz.locator("[id$=':edycja'] .ui-row-editor-pencil").click();
		wiersz.locator("[id$=':miejscaEdycja']").fill("25");
		wiersz.locator("[id$=':edycja'] .ui-row-editor-check").click();

		assertThat(komunikaty("form:msgs")).containsText(LICZBA_MIEJSC);
		otworz("pokoj.xhtml");
		assertThat(wiersze(TABELA, KOLUMNA_NUMERU, "101").locator("td:nth-child(" + KOLUMNA_MIEJSC + ")"))
				.hasText("1");
	}

	/**
	 * Zajętego pokoju nie da się edytować: po kwaterowaniu aktywny ołówek mają tylko puste
	 * pokoje, a zajęte mają wyszarzony, z podpowiedzią, dlaczego. Strona sprawdza to
	 * na liście mieszkańców każdego pokoju.
	 */
	@Test
	void testWyszarzonegoOlowkaPrzyZajetychPokojach() {
		zakwateruj();
		Set<String> zajete = new HashSet<>(pokojeNaStronieGlownej());
		Assertions.assertFalse(zajete.isEmpty(), "Po kwaterowaniu część pokoi powinna być zajęta");

		otworz("pokoj.xhtml");
		for (String numer : List.of("101", "102", "103", "104")) {
			Locator wiersz = wiersze(TABELA, KOLUMNA_NUMERU, numer);
			boolean zajety = zajete.contains(numer);
			assertThat(wiersz.locator(".ui-row-editor-pencil")).hasCount(zajety ? 0 : 1);
			assertThat(wiersz.locator(OLOWEK_WYSZARZONY)).hasCount(zajety ? 1 : 0);
			if (zajety) {
				assertThat(wiersz.locator(OLOWEK_WYSZARZONY))
						.hasAttribute("title", "Pokój zajęty, najpierw opróżnij akademik");
			}
		}
	}

	/** Zajętego pokoju nie da się usunąć: zamiast kosza ma wyszarzony kosz z podpowiedzią. */
	@Test
	void testWyszarzonegoKoszaPrzyZajetychPokojach() {
		zakwateruj();
		Set<String> zajete = new HashSet<>(pokojeNaStronieGlownej());

		otworz("pokoj.xhtml");
		for (String numer : List.of("101", "102", "103", "104")) {
			Locator wiersz = wiersze(TABELA, KOLUMNA_NUMERU, numer);
			boolean zajety = zajete.contains(numer);
			assertThat(wiersz.locator(KOSZ)).hasCount(zajety ? 0 : 1);
			assertThat(wiersz.locator(KOSZ_WYSZARZONY)).hasCount(zajety ? 1 : 0);
			if (zajety) {
				assertThat(wiersz.locator(KOSZ_WYSZARZONY))
						.hasAttribute("title", "Pokój zajęty, najpierw opróżnij akademik");
			}
		}
	}

	/**
	 * Pokoje są uporządkowane według numeru: pokój 100 dodany po imporcie od razu stoi
	 * na początku, bez ponownego wejścia na stronę.
	 */
	@Test
	void testKolejnosciPokoi() {
		dodajPokoj("100", "2");
		assertThat(komunikaty(KOMUNIKATY_OKIENEK)).containsText("numerPokoju=100");

		assertThat(element(TABELA + "_data").locator(":scope > tr > td:nth-child(" + KOLUMNA_NUMERU + ")"))
				.hasText(new String[] {"100", "101", "102", "103", "104"});
	}

	private void dodajPokoj(String numer, String miejsca) {
		element("menu:nowyPokoj").click();
		element("nowyPokoj:numer").fill(numer);
		element("nowyPokoj:miejsca").fill(miejsca);
		element("nowyPokoj:zapisz").click();
	}
}
