package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/**
 * Testy E2E strony studentów, czyli strony głównej: kolumny i kolejność tabeli, dodawanie
 * w okienku otwieranym z menu, edycja wiersza, usuwanie, praca w dwóch kartach i blokada
 * edycji oraz usuwania zakwaterowanych.
 */
class StudenciIT extends PodstawaE2E {

	private static final String TABELA = "form:studentTab";
	private static final int KOLUMNA_NAZWISKA = 3;
	private static final String OLOWEK_WYSZARZONY = "[id$=':edycjaZablokowana']";
	private static final String KOSZ = "[id$=':usun']";
	private static final String KOSZ_WYSZARZONY = "[id$=':usunZablokowany']";
	private static final String OKNO = "oknoStudenta";
	/** Widoczne nazwiska; komórka z edytorem zawiera też ukryte pole edycji. */
	private static final String NAZWISKA = "[id='form:studentTab_data'] > tr > td:nth-child(3) .ui-cell-editor-output";

	@BeforeEach
	void przygotuj() {
		zaimportuj();
		otworz("akademik.xhtml");
	}

	/** Tabela pokazuje pokój na początku wiersza, a identyfikator studenta przed przyciskami. */
	@Test
	void testKolumnTabeli() {
		assertThat(element(TABELA).locator("thead th"))
				.hasText(new String[] {"Pokój", "Imię", "Nazwisko", "Płeć", "Id studenta", "", ""});
	}

	/**
	 * Studenci stoją według nazwisk, a kwaterowanie nie zmienia kolejności wierszy:
	 * pokoje z mieszkańcami pokazuje raport.
	 */
	@Test
	void testKolejnosciNiezaleznejOdKwaterowania() {
		List<String> alfabetycznie = List.of("Kaleta", "Kaptur", "Kapucyn", "Kowal", "Kowalska", "Kowalski", "Kulka");
		Assertions.assertEquals(alfabetycznie, nazwiskaWTabeli(), "Przed kwaterowaniem");

		zakwateruj();

		Assertions.assertEquals(alfabetycznie, nazwiskaWTabeli(), "Po kwaterowaniu");
	}

	/** Po udanym zapisie okienko się zamyka, a tabela pokazuje nowego studenta. */
	@Test
	void testDodaniaStudenta() {
		dodajStudenta("Anna", "Nowak", "Kobieta");

		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("Nowy student");
		assertThat(element(OKNO)).isHidden();
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Nowak")).hasCount(1);
	}

	/**
	 * Po imporcie nikt nie ma pokoju, więc studenci są uporządkowani według nazwisk:
	 * nowy student stoi od razu na swoim miejscu, a nie na końcu tabeli.
	 */
	@Test
	void testMiejscaNowegoStudenta() {
		dodajStudenta("Adam", "Abacki", "Mężczyzna");

		assertThat(element(OKNO)).isHidden();
		assertThat(element(TABELA + "_data").locator(":scope > tr").first()
				.locator("td:nth-child(" + KOLUMNA_NAZWISKA + ") .ui-cell-editor-output")).hasText("Abacki");
	}

	/** Puste pola zostawiają okienko otwarte, z komunikatami w okienku. */
	@Test
	void testPustegoStudenta() {
		element("menu:nowyStudent").click();
		element("nowyStudent:zapisz").click();

		assertThat(element("nowyStudent:bledy")).containsText("Podaj imię studenta");
		assertThat(element(OKNO)).isVisible();
	}

	/** Anulowanie zamyka okienko i czyści pola, więc po ponownym otwarciu nie ma starych wpisów. */
	@Test
	void testAnulowaniaOkienka() {
		element("menu:nowyStudent").click();
		element("nowyStudent:imie").fill("Anna");
		element("nowyStudent:anuluj").click();
		assertThat(element(OKNO)).isHidden();

		element("menu:nowyStudent").click();
		assertThat(element(OKNO)).isVisible();
		assertThat(element("nowyStudent:imie")).hasValue("");
	}

	@Test
	void testEdycjiNazwiska() {
		Locator wiersz = wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur");
		wiersz.locator("[id$=':edycja'] .ui-row-editor-pencil").click();
		wiersz.locator("[id$=':nazwiskoEdycja']").fill("Kapturowa");
		wiersz.locator("[id$=':edycja'] .ui-row-editor-check").click();

		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("nazwisko=Kapturowa");
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kapturowa")).hasCount(1);
	}

	@Test
	void testPustegoNazwiskaPrzyEdycji() {
		Locator wiersz = wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur");
		wiersz.locator("[id$=':edycja'] .ui-row-editor-pencil").click();
		wiersz.locator("[id$=':nazwiskoEdycja']").fill("");
		wiersz.locator("[id$=':edycja'] .ui-row-editor-check").click();

		assertThat(komunikaty(DYMEK_BLEDOW)).containsText("Podaj nazwisko studenta");
	}

	/**
	 * Zakwaterowanego studenta nie da się edytować: zamiast ołówka ma wyszarzony ołówek
	 * z podpowiedzią. Przy danych z przykładu kwaterowanie mieści wszystkich 7 studentów.
	 */
	@Test
	void testWyszarzonegoOlowkaPrzyZakwaterowanych() {
		zakwateruj();

		otworz("akademik.xhtml");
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

		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("Usunięto studenta");
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur")).hasCount(0);
	}

	/** Zakwaterowanego studenta nie da się usunąć: zamiast kosza ma wyszarzony kosz z podpowiedzią. */
	@Test
	void testWyszarzonegoKoszaPrzyZakwaterowanych() {
		zakwateruj();

		otworz("akademik.xhtml");
		Locator tabela = element(TABELA + "_data");
		assertThat(tabela.locator(KOSZ)).hasCount(0);
		assertThat(tabela.locator(KOSZ_WYSZARZONY)).hasCount(7);
		assertThat(tabela.locator(KOSZ_WYSZARZONY).first())
				.hasAttribute("title", "Student zakwaterowany, najpierw opróżnij akademik");
	}

	/** Pytanie o potwierdzenie mówi, kogo dotyczy. */
	@Test
	void testPytaniaOUsuniecie() {
		wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur").locator(KOSZ).click();

		assertThat(pytanie()).containsText("Usunąć ze spisu: Janina Kaptur?");
	}

	/** Kosz kliknięty w drugiej karcie nie zmienia osoby wybranej do usunięcia w pierwszej. */
	@Test
	void testKoszaWDwochKartach() {
		Page pierwsza = strona;
		wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur").locator(KOSZ).click();
		assertThat(pytanie()).isVisible();

		strona = nowaKarta("akademik.xhtml");
		wiersze(TABELA, KOLUMNA_NAZWISKA, "Kulka").locator(KOSZ).click();
		assertThat(pytanie()).isVisible();

		strona = pierwsza;
		element("form:usunTak").click();
		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("Usunięto studenta Janina Kaptur");
		otworz("akademik.xhtml");
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur")).hasCount(0);
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kulka")).hasCount(1);
	}

	/** Student dodany w drugiej karcie przesuwa wiersze w bazie, ale kosz w pierwszej usuwa tego, kogo widać. */
	@Test
	void testKoszaPoDodaniuWDrugiejKarcie() {
		dodajWDrugiejKarcie();

		wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur").locator(KOSZ).click();
		element("form:usunTak").click();
		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("Usunięto studenta Janina Kaptur");
		otworz("akademik.xhtml");
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur")).hasCount(0);
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaleta")).hasCount(1);
	}

	/** Tak samo edycja: zmienia się osoba z edytowanego wiersza, a nie ta, która stoi teraz na jego miejscu. */
	@Test
	void testEdycjiPoDodaniuWDrugiejKarcie() {
		dodajWDrugiejKarcie();

		Locator wiersz = wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur");
		wiersz.locator("[id$=':edycja'] .ui-row-editor-pencil").click();
		wiersz.locator("[id$=':nazwiskoEdycja']").fill("Kapturowa");
		wiersz.locator("[id$=':edycja'] .ui-row-editor-check").click();
		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("nazwisko=Kapturowa");

		otworz("akademik.xhtml");
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaleta")).hasCount(1);
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur")).hasCount(0);
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kapturowa")).hasCount(1);
	}

	/** Zapis ze starej karty nie kasuje poprawki z drugiej: jest komunikat, a tabela pokazuje nowe dane. */
	@Test
	void testEdycjiWDwochKartach() {
		wDrugiejKarcie(() -> zmienNazwisko("Kaptur", "Kapturowa"));

		zmienNazwisko("Kaptur", "Kapturek");

		assertThat(komunikaty(DYMEK_BLEDOW)).containsText("Ktoś w międzyczasie zmienił lub usunął te dane");
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kapturowa")).hasCount(1);
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kapturek")).hasCount(0);
	}

	/** Studenta poprawionego w drugiej karcie nie da się usunąć ze starej, dopóki nie widać nowych danych. */
	@Test
	void testUsunieciaZmienionegoWDrugiejKarcie() {
		wDrugiejKarcie(() -> zmienNazwisko("Kaptur", "Kapturowa"));

		wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur").locator(KOSZ).click();
		element("form:usunTak").click();

		assertThat(komunikaty(DYMEK_BLEDOW)).containsText("Ktoś w międzyczasie zmienił lub usunął te dane");
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kapturowa")).hasCount(1);
	}

	/** Import zakłada wszystkich studentów od nowa, więc student ze starej karty już nie istnieje. */
	@Test
	void testEdycjiPoImporcieWDrugiejKarcie() {
		wDrugiejKarcie(this::zaimportuj);

		zmienNazwisko("Kaptur", "Kapturowa");

		assertThat(komunikaty(DYMEK_BLEDOW)).containsText("Ktoś w międzyczasie zmienił lub usunął te dane");
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kaptur")).hasCount(1);
	}

	/** Dwie edycje tego samego wiersza bez odświeżenia strony: własna wcześniejsza zmiana to nie konflikt. */
	@Test
	void testDwochEdycjiPodRzad() {
		zmienNazwisko("Kaptur", "Kapturowa");
		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("nazwisko=Kapturowa");
		zamknijKomunikat(DYMEK_INFORMACJI);

		zmienNazwisko("Kapturowa", "Kapturek");

		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("nazwisko=Kapturek");
		otworz("akademik.xhtml");
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Kapturek")).hasCount(1);
	}

	/** Zmienia nazwisko w wierszu tabeli i zatwierdza; wynik sprawdza test. */
	private void zmienNazwisko(String stare, String nowe) {
		Locator wiersz = wiersze(TABELA, KOLUMNA_NAZWISKA, stare);
		wiersz.locator("[id$=':edycja'] .ui-row-editor-pencil").click();
		wiersz.locator("[id$=':nazwiskoEdycja']").fill(nowe);
		wiersz.locator("[id$=':edycja'] .ui-row-editor-check").click();
	}

	/** Wykonuje czynność w drugiej karcie, czeka na informację o jej powodzeniu i wraca do pierwszej. */
	private void wDrugiejKarcie(Runnable czynnosc) {
		Page pierwsza = strona;
		strona = nowaKarta("akademik.xhtml");
		czynnosc.run();
		assertThat(komunikaty(DYMEK_INFORMACJI)).isVisible();
		strona = pierwsza;
	}

	/** Dodaje w drugiej karcie studenta, który staje na początku listy, i wraca do pierwszej. */
	private void dodajWDrugiejKarcie() {
		Page pierwsza = strona;
		strona = nowaKarta("akademik.xhtml");
		dodajStudenta("Adam", "Abacki", "Mężczyzna");
		assertThat(wiersze(TABELA, KOLUMNA_NAZWISKA, "Abacki")).hasCount(1);
		strona = pierwsza;
	}

	private void dodajStudenta(String imie, String nazwisko, String plec) {
		element("menu:nowyStudent").click();
		element("nowyStudent:imie").fill(imie);
		element("nowyStudent:nazwisko").fill(nazwisko);
		element("nowyStudent:plec").getByText(plec).click();
		element("nowyStudent:zapisz").click();
	}

	private List<String> nazwiskaWTabeli() {
		return strona.locator(NAZWISKA).allTextContents().stream().map(String::strip).toList();
	}
}
