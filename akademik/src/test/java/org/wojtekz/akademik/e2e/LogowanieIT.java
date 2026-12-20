package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;

/**
 * Testy E2E logowania i wylogowania. Każdy test zaczyna bez sesji, więc sam decyduje,
 * czy i jak się zalogować.
 */
class LogowanieIT extends PodstawaE2E {

	/** Adres strony logowania, z parametrami albo bez. */
	private static final Pattern STRONA_LOGOWANIA = Pattern.compile(".*/login\\.xhtml.*");

	@Override
	protected boolean zalogujPrzedTestem() {
		return false;
	}

	/**
	 * Strona bez sesji przenosi na logowanie, a po zalogowaniu przeglądarka wraca
	 * na stronę, o którą prosiła (Spring Security dokleja wtedy do adresu parametr {@code continue}).
	 */
	@Test
	void testPrzekierowaniaDoLogowania() {
		otworz("pokoj.xhtml");

		assertThat(strona).hasURL(STRONA_LOGOWANIA);
		assertThat(element("username")).isVisible();

		element("username").fill(UZYTKOWNIK);
		element("password").fill(HASLO);
		element("zaloguj").click();

		assertThat(strona).hasURL(Pattern.compile(".*/pokoj\\.xhtml(\\?.*)?$"));
		assertThat(element("form:pokojTab")).isVisible();
	}

	/** Złe hasło zostawia na stronie logowania z komunikatem, bez wskazania, co było złe. */
	@Test
	void testZlegoHasla() {
		zaloguj(UZYTKOWNIK, HASLO + "-zle");

		assertThat(strona).hasURL(STRONA_LOGOWANIA);
		assertThat(element("bladLogowania")).hasText("Zły login lub hasło.");
	}

	/** Po zalogowaniu strona główna, a w menu nazwa zalogowanego użytkownika. */
	@Test
	void testZalogowania() {
		zaloguj(UZYTKOWNIK, HASLO);

		assertThat(strona).hasURL(Pattern.compile(".*/akademik\\.xhtml(\\?.*)?$"));
		assertThat(element("menu:uzytkownik")).hasText(UZYTKOWNIK);
	}

	/**
	 * „Wyloguj” w menu kończy sesję: strona logowania z komunikatem, a kolejna strona
	 * aplikacji znowu przenosi na logowanie.
	 */
	@Test
	void testWylogowania() {
		zaloguj(UZYTKOWNIK, HASLO);
		element("menu:wyloguj").click();

		assertThat(strona).hasURL(STRONA_LOGOWANIA);
		assertThat(element("wylogowano")).hasText("Wylogowano.");

		otworz("pokoj.xhtml");
		assertThat(strona).hasURL(STRONA_LOGOWANIA);
	}

	/**
	 * Żądanie POST bez tokenu CSRF (Cross-Site Request Forgery) zalogowanego użytkownika
	 * jest odrzucone, zanim dotrze do JSF: tak wyglądałoby żądanie podrzucone przez obcą stronę,
	 * do którego przeglądarka dokleja ciasteczko sesji.
	 */
	@Test
	void testPostuBezTokenu() {
		zaloguj(UZYTKOWNIK, HASLO);
		assertThat(strona).hasURL(Pattern.compile(".*/akademik\\.xhtml(\\?.*)?$"));

		APIResponse odpowiedz = strona.request().post(ADRES + "faces/pokoj.xhtml",
				RequestOptions.create().setForm(FormData.create().set("form", "form")).setMaxRedirects(0));

		Assertions.assertEquals(403, odpowiedz.status());
	}
}
