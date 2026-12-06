package org.wojtekz.akademik.e2e;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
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
 */
abstract class PodstawaE2E {

	/** Adres aplikacji, zakończony ukośnikiem. */
	protected static final String ADRES = System.getProperty("akademik.e2e.adres", "http://localhost:8180/akademik/");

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
		strona = kontekst.newPage();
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
}
