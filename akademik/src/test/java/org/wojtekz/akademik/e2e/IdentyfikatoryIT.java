package org.wojtekz.akademik.e2e;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Umowa między stronami a testami E2E: elementy, których używają testy, mają stałe
 * identyfikatory. Identyfikatory nadawane automatycznie przez JSF (np. {@code j_idt12})
 * zmieniają się przy przebudowie strony, a z nimi psułyby się testy.
 * <p>
 * Pełny identyfikator elementu w HTML to identyfikator formularza, dwukropek i identyfikator
 * pola, np. {@code form:zapisz}. Elementy z wierszy tabel sprawdzają testy scenariuszy,
 * bo wiersze pojawiają się dopiero przy danych w bazie.
 */
class IdentyfikatoryIT extends PodstawaE2E {

	/**
	 * Element o podanym identyfikatorze występuje na stronie dokładnie raz. Liczy go zwykłe
	 * {@code count()} bez czekania, bo strona jest już wczytana, a asercje Playwrighta przy
	 * brakującym elemencie czekałyby kilka sekund.
	 *
	 * @param plik strona aplikacji
	 * @param identyfikator pełny identyfikator elementu w HTML
	 */
	@ParameterizedTest(name = "{0}: {1}")
	@CsvSource({
		"akademik.xhtml, komunikaty",
		"akademik.xhtml, ostrzezenia",
		"akademik.xhtml, bledy",
		"akademik.xhtml, menu:studenci",
		"akademik.xhtml, menu:nowyStudent",
		"akademik.xhtml, menu:pokoje",
		"akademik.xhtml, menu:nowyPokoj",
		"akademik.xhtml, menu:kwaterowanie",
		"akademik.xhtml, menu:oproznienie",
		"akademik.xhtml, menu:import",
		"akademik.xhtml, menu:eksport",
		"akademik.xhtml, menu:raportXml",
		"akademik.xhtml, menu:raport",
		"akademik.xhtml, menu:uzytkownik",
		"akademik.xhtml, menu:wyloguj",
		"login.xhtml, username",
		"login.xhtml, password",
		"login.xhtml, zaloguj",
		"akademik.xhtml, oknoStudenta",
		"akademik.xhtml, nowyStudent:imie",
		"akademik.xhtml, nowyStudent:nazwisko",
		"akademik.xhtml, nowyStudent:plec",
		"akademik.xhtml, nowyStudent:bledy",
		"akademik.xhtml, nowyStudent:zapisz",
		"akademik.xhtml, nowyStudent:anuluj",
		"akademik.xhtml, oknoPokoju",
		"akademik.xhtml, nowyPokoj:numer",
		"akademik.xhtml, nowyPokoj:miejsca",
		"akademik.xhtml, nowyPokoj:bledy",
		"akademik.xhtml, nowyPokoj:zapisz",
		"akademik.xhtml, nowyPokoj:anuluj",
		"akademik.xhtml, kwaterowanie:tak",
		"akademik.xhtml, kwaterowanie:nie",
		"akademik.xhtml, oproznienie:tak",
		"akademik.xhtml, oproznienie:nie",
		"akademik.xhtml, importForm:plik_input",
		"akademik.xhtml, importForm:importTak",
		"akademik.xhtml, importForm:importNie",
		"akademik.xhtml, nazwaPlikuImportu",
		"pokoj.xhtml, nowyPokoj:zapisz",
		"pokoj.xhtml, importForm:importTak",
		"pokoj.xhtml, form:pokojTab",
		"pokoj.xhtml, form:usunTak",
		"pokoj.xhtml, form:usunNie",
		"akademik.xhtml, form:studentTab",
		"akademik.xhtml, form:usunTak",
		"akademik.xhtml, form:usunNie"
	})
	void testStalegoIdentyfikatora(String plik, String identyfikator) {
		otworz(plik);

		Assertions.assertEquals(1, strona.locator("[id='" + identyfikator + "']").count(),
				"Na stronie " + plik + " powinien być dokładnie jeden element o id " + identyfikator);
	}
}
