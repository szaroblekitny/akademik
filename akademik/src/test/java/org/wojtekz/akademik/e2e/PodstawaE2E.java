package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.FileChooser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

/**
 * Wspólna podstawa testów E2E (end-to-end): przeglądarka Chromium sterowana przez Playwright
 * i adres aplikacji wdrożonej w Tomcacie z bazą PostgreSQL.
 * <p>
 * Testy uruchamia Failsafe w {@code mvn verify}, po tym jak Cargo postawi Tomcata.
 * Adres aplikacji przychodzi z właściwości systemowej {@code akademik.e2e.adres}
 * ustawianej w {@code pom.xml}.
 * <p>
 * Jedna przeglądarka na klasę testów, bo jej start trwa; każdy test dostaje własny
 * kontekst (osobne ciasteczka i sesję HTTP), więc testy nie widzą swoich sesji.
 * <p>
 * Aplikacja wpuszcza tylko zalogowanych, więc przed każdym testem przeglądarka loguje się
 * jako testowy użytkownik. Jego login i hasło są w {@code ~/.m2/settings.xml}
 * (właściwości {@code akademik.e2e.uzytkownik} i {@code akademik.e2e.hasloUzytkownika}),
 * a {@code pom.xml} przekazuje je testom jako właściwości systemowe.
 */
abstract class PodstawaE2E {

	/** Adres aplikacji, zakończony ukośnikiem. */
	protected static final String ADRES = System.getProperty("akademik.e2e.adres", "http://localhost:8180/akademik/");

	/** Login testowego użytkownika z rolą KIEROWNIK. */
	protected static final String UZYTKOWNIK = System.getProperty("akademik.e2e.uzytkownik");

	/** Hasło testowego użytkownika. */
	protected static final String HASLO = System.getProperty("akademik.e2e.hasloUzytkownika");

	/** Plik z danymi: 4 pokoje (101–104, razem 10 miejsc) i 7 studentów, w tym 2 kobiety. */
	protected static final Path PRZYKLAD = Path.of("src/test/resources/dane/przyklad.xml");

	/**
	 * Najdłuższe czekanie na element, w milisekundach. Domyślne 30 sekund Playwrighta
	 * przy brakującym elemencie niepotrzebnie wydłuża testy.
	 */
	private static final double CZEKANIE = 5000;

	/** Dymek szablonu z informacjami, wspólny dla wszystkich stron. */
	protected static final String DYMEK_INFORMACJI = "komunikaty";

	/** Dymek szablonu z błędami, wspólny dla wszystkich stron. */
	protected static final String DYMEK_BLEDOW = "bledy";

	private static Playwright playwright;
	private static Browser przegladarka;

	private BrowserContext kontekst;

	/** Karta przeglądarki dla bieżącego testu. */
	protected Page strona;

	@BeforeAll
	static void uruchomPrzegladarke() {
		playwright = Playwright.create();
		przegladarka = playwright.chromium().launch();
	}

	@AfterAll
	static void zamknijPrzegladarke() {
		playwright.close();
	}

	@BeforeEach
	void otworzKarte() {
		kontekst = przegladarka.newContext();
		kontekst.setDefaultTimeout(CZEKANIE);
		strona = kontekst.newPage();
		if (zalogujPrzedTestem()) {
			zaloguj(UZYTKOWNIK, HASLO);
			assertThat(strona).not().hasURL(Pattern.compile(".*login\\.xhtml.*"));
		}
	}

	/**
	 * Czy przed testem zalogować testowego użytkownika. Testy samego logowania zaczynają
	 * bez sesji i nadpisują tę metodę.
	 *
	 * @return {@code true}, gdy test ma zacząć jako zalogowany użytkownik
	 */
	protected boolean zalogujPrzedTestem() {
		return true;
	}

	/**
	 * Loguje się na stronie logowania podanym loginem i hasłem. Nie sprawdza wyniku,
	 * bo testy logowania próbują też złego hasła.
	 *
	 * @param login login użytkownika
	 * @param haslo hasło użytkownika
	 */
	protected void zaloguj(String login, String haslo) {
		if (login == null || login.startsWith("${") || haslo == null || haslo.startsWith("${")) {
			Assertions.fail("Brak loginu albo hasła testowego użytkownika w ~/.m2/settings.xml");
		}
		otworz("login.xhtml");
		element("username").fill(login);
		element("password").fill(haslo);
		element("zaloguj").click();
	}

	@AfterEach
	void zamknijKarte() {
		kontekst.close();
	}

	/**
	 * Otwiera stronę aplikacji.
	 *
	 * @param plik nazwa pliku strony, np. {@code pokoj.xhtml}
	 */
	protected void otworz(String plik) {
		strona.navigate(ADRES + "faces/" + plik);
	}

	/**
	 * Otwiera stronę aplikacji w nowej karcie tej samej przeglądarki, czyli w tej samej sesji.
	 * Metody tej klasy działają na karcie z pola {@link #strona}, więc test przełącza karty,
	 * podstawiając je pod to pole.
	 *
	 * @param plik nazwa pliku strony, np. {@code pokoj.xhtml}
	 * @return nowa karta
	 */
	protected Page nowaKarta(String plik) {
		Page karta = kontekst.newPage();
		karta.navigate(ADRES + "faces/" + plik);
		return karta;
	}

	/** @return okienko z pytaniem o potwierdzenie, widoczne w bieżącej karcie */
	protected Locator pytanie() {
		return strona.locator(".ui-confirm-dialog:visible");
	}

	/**
	 * Element o podanym identyfikatorze. Selektor atrybutu zamiast {@code #id}, bo dwukropek
	 * w identyfikatorach JSF trzeba by w CSS poprzedzać ukośnikiem.
	 *
	 * @param identyfikator pełny identyfikator elementu w HTML, np. {@code form:zapisz}
	 * @return lokalizator elementu
	 */
	protected Locator element(String identyfikator) {
		return strona.locator("[id='" + identyfikator + "']");
	}

	/**
	 * Komunikaty wyświetlone przez growl. Serwer rysuje w miejscu growla pusty element,
	 * a skrypt PrimeFaces wstawia komunikaty do osobnego kontenera z końcówką {@code _container}.
	 *
	 * @param identyfikatorGrowla pełny identyfikator growla, np. {@link #DYMEK_INFORMACJI}
	 * @return lokalizator kontenera komunikatów
	 */
	protected Locator komunikaty(String identyfikatorGrowla) {
		return element(identyfikatorGrowla + "_container");
	}

	/**
	 * Zamyka komunikat w dymku i czeka, aż zniknie. Dymek stoi nad prawym brzegiem tabeli
	 * i zasłania ołówki oraz kosze, więc bez tego nie da się w nie kliknąć. Krzyżyk pojawia
	 * się dopiero po najechaniu myszą, dlatego kliknięcie idzie prosto do niego.
	 *
	 * @param identyfikatorGrowla pełny identyfikator growla, np. {@link #DYMEK_INFORMACJI}
	 */
	protected void zamknijKomunikat(String identyfikatorGrowla) {
		Locator komunikat = komunikaty(identyfikatorGrowla).locator(".ui-growl-item-container");
		komunikat.locator(".ui-growl-icon-close").dispatchEvent("click");
		assertThat(komunikat).hasCount(0);
	}

	/**
	 * Wiersze tabeli PrimeFaces, w których podana kolumna ma dokładnie podany tekst.
	 * Dokładnie, bo np. numer pokoju 101 nie może pasować do identyfikatora 1101.
	 * Tekst jest szukany wewnątrz komórki, bo w tabelach z edycją siedzi on w elementach
	 * edytora komórki, a nie bezpośrednio w {@code td}.
	 *
	 * @param identyfikatorTabeli pełny identyfikator tabeli, np. {@code form:pokojTab}
	 * @param kolumna numer kolumny, od 1
	 * @param tekst cała zawartość komórki
	 * @return lokalizator pasujących wierszy
	 */
	protected Locator wiersze(String identyfikatorTabeli, int kolumna, String tekst) {
		Locator komorka = strona.locator("td:nth-child(" + kolumna + ")")
				.getByText(tekst, new Locator.GetByTextOptions().setExact(true));
		return element(identyfikatorTabeli + "_data").locator(":scope > tr")
				.filter(new Locator.FilterOptions().setHas(komorka));
	}

	/**
	 * Zastępuje dane w bazie zawartością pliku {@link #PRZYKLAD} przez pozycję „Import”
	 * w menu, tak jak zrobiłby to użytkownik: menu otwiera systemowe okno wyboru pliku,
	 * a po wyborze strona pyta o potwierdzenie. Każdy test scenariusza zaczyna od tych
	 * samych danych.
	 */
	protected void zaimportuj() {
		wyslijPlik(PRZYKLAD);
		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("wczytano pokoi 4, studentów 7");
	}

	/**
	 * Wysyła plik pozycją „Import” w menu i potwierdza. Wyniku nie sprawdza, bo testy wysyłają
	 * też złe pliki.
	 *
	 * @param plik plik z danymi
	 */
	protected void wyslijPlik(Path plik) {
		otworz("akademik.xhtml");
		FileChooser okno = strona.waitForFileChooser(() -> element("menu:import").click());
		okno.setFiles(plik);
		element("importForm:importTak").click();
	}

	/**
	 * Kwateruje studentów pozycją „Kwaterowanie” w menu strony głównej, potwierdzając
	 * w okienku. Przy danych z {@link #PRZYKLAD} miejsc wystarcza dla wszystkich.
	 */
	protected void zakwateruj() {
		otworz("akademik.xhtml");
		element("menu:kwaterowanie").click();
		element("kwaterowanie:tak").click();
		assertThat(komunikaty(DYMEK_INFORMACJI)).containsText("Kwaterowanie udane");
	}

	/**
	 * Numery pokoi z pierwszej kolumny tabeli studentów na stronie głównej, po jednym
	 * na studenta. Student bez pokoju ma pusty napis.
	 *
	 * @return numery pokoi w kolejności wierszy tabeli
	 */
	protected List<String> pokojeNaStronieGlownej() {
		otworz("akademik.xhtml");
		return pokojeWTabeliStudentow();
	}

	/**
	 * Numery pokoi z pierwszej kolumny tabeli studentów na bieżącej stronie, bez jej
	 * ponownego otwierania. Student bez pokoju ma pusty napis.
	 *
	 * @return numery pokoi w kolejności wierszy tabeli
	 */
	protected List<String> pokojeWTabeliStudentow() {
		return strona.locator("[id='form:studentTab_data'] > tr > td:first-child").allTextContents();
	}
}
