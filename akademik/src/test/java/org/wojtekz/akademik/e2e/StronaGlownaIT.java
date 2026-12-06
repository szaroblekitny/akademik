package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;

/**
 * Test E2E (end-to-end) strony głównej: prawdziwa przeglądarka otwiera aplikację
 * wdrożoną w Tomcacie z bazą PostgreSQL.
 * <p>
 * Uruchamia go Failsafe w {@code mvn verify}, po tym jak Cargo postawi Tomcata.
 * Adres aplikacji przychodzi z właściwości systemowej {@code akademik.e2e.adres}
 * ustawianej w {@code pom.xml}.
 * <p>
 * Jedna przeglądarka na całą klasę, bo jej start trwa; każdy test dostaje własny
 * kontekst (osobne ciasteczka i sesję HTTP), więc testy nie widzą swoich sesji.
 */
class StronaGlownaIT {

	private static final String ADRES = System.getProperty("akademik.e2e.adres", "http://localhost:8180/akademik/");

	private static Playwright playwright;
	private static Browser przegladarka;

	private BrowserContext kontekst;
	private Page strona;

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
	 * Strona główna pokazuje nagłówek i tabelę kwaterunków. Tabela czyta studentów z bazy,
	 * więc błąd połączenia z bazą przeniósłby na stronę błędu i nagłówka by nie było.
	 */
	@Test
	void testOtwarciaStronyGlownej() {
		strona.navigate(ADRES);

		assertThat(strona).hasTitle("Akademik");
		assertThat(strona.getByRole(AriaRole.HEADING,
				new Page.GetByRoleOptions().setName("Obsługa akademika"))).isVisible();
		assertThat(strona.getByRole(AriaRole.BUTTON,
				new Page.GetByRoleOptions().setName("Kwaterowanie"))).isVisible();
	}
}
