package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Download;

/**
 * Testy E2E użytkownika z rolą PODGLAD: ogląda studentów, pokoje i raport oraz tworzy
 * pliki, ale nie widzi niczego, co zmienia dane. Jego login i hasło są w
 * {@code ~/.m2/settings.xml} (właściwości {@code akademik.e2e.uzytkownikPodglad}
 * i {@code akademik.e2e.hasloPodglad}).
 * <p>
 * Testy nie zakładają żadnych danych, bo rola PODGLAD nie może importować; sprawdzają
 * nagłówki tabel, które są zawsze, niezależnie od zawartości bazy.
 */
class PodgladIT extends PodstawaE2E {

	/** Login testowego użytkownika z rolą PODGLAD. */
	private static final String PODGLAD = System.getProperty("akademik.e2e.uzytkownikPodglad");

	/** Hasło testowego użytkownika z rolą PODGLAD. */
	private static final String HASLO_PODGLADU = System.getProperty("akademik.e2e.hasloPodglad");

	@Override
	protected boolean zalogujPrzedTestem() {
		return false;
	}

	@BeforeEach
	void zalogujPodglad() {
		zaloguj(PODGLAD, HASLO_PODGLADU);
		assertThat(strona).not().hasURL(Pattern.compile(".*login\\.xhtml.*"));
	}

	/**
	 * Menu ma tylko pozycje do oglądania i tworzenia plików. Okienek, które zmieniają dane,
	 * nie ma w HTML-u wcale, więc nie da się ich otworzyć ani wysłać.
	 */
	@Test
	void testMenu() {
		otworz("akademik.xhtml");

		assertThat(element("menu").locator(".ui-menuitem-link")).hasText(new String[] {
			"Studenci", "Pokoje", "Raport", "Eksport", "Raport XML", PODGLAD, "Wyloguj"
		});
		for (String formularz : new String[] {"nowyStudent", "nowyPokoj", "kwaterowanie", "oproznienie", "importForm"}) {
			assertThat(element(formularz)).hasCount(0);
		}
	}

	/** Tabela studentów bez kolumn z ołówkiem i koszem: pokój, imię, nazwisko, płeć, ID. */
	@Test
	void testStudentow() {
		otworz("akademik.xhtml");

		assertThat(element("form:studentTab").locator("thead th")).hasCount(5);
		assertThat(strona.locator(".kolumnaedycji, .kolumnakasowania")).hasCount(0);
	}

	/** Tabela pokoi bez kolumn z ołówkiem i koszem: ID, numer, liczba miejsc. */
	@Test
	void testPokoi() {
		otworz("pokoj.xhtml");

		assertThat(element("form:pokojTab").locator("thead th")).hasCount(3);
		assertThat(strona.locator(".kolumnaedycji, .kolumnakasowania")).hasCount(0);
	}

	/** Raport kwaterunku jest do oglądania. */
	@Test
	void testRaportu() {
		otworz("raport.xhtml");

		assertThat(element("raport:pokoje")).isVisible();
	}

	/** Eksport tylko czyta bazę, więc rola PODGLAD tworzy plik danych. */
	@Test
	void testEksportu() {
		otworz("akademik.xhtml");

		Download plik = strona.waitForDownload(() -> element("menu:eksport").click());

		Assertions.assertEquals("akademik.xml", plik.suggestedFilename());
	}
}
