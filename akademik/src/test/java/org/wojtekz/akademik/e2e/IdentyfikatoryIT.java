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
		"akademik.xhtml, glownemsgs",
		"akademik.xhtml, menu:stronaGlowna",
		"akademik.xhtml, menu:studenci",
		"akademik.xhtml, menu:pokoje",
		"akademik.xhtml, menu:import",
		"akademik.xhtml, menu:eksport",
		"akademik.xhtml, menu:kwaterowanie",
		"akademik.xhtml, glowny:raportXml",
		"akademik.xhtml, glowny:raportHtml",
		"akademik.xhtml, kwaterunek",
		"pokoj.xhtml, form:msgs",
		"pokoj.xhtml, form:pokojTab",
		"pokoj.xhtml, form:numerPok",
		"pokoj.xhtml, form:liczbaMiejsc",
		"pokoj.xhtml, form:zapisz",
		"pokoj.xhtml, form:usunTak",
		"pokoj.xhtml, form:usunNie",
		"student.xhtml, form:msgs",
		"student.xhtml, form:studentTab",
		"student.xhtml, form:imie",
		"student.xhtml, form:nazwisko",
		"student.xhtml, form:plec",
		"student.xhtml, form:zapisz",
		"student.xhtml, form:usunTak",
		"student.xhtml, form:usunNie",
		"kwateruj.xhtml, kwaterowanie:kwamsgs",
		"kwateruj.xhtml, kwaterowanie:zakwateruj",
		"kwateruj.xhtml, kwaterowanie:oproznij",
		"import.xhtml, importmess",
		"import.xhtml, importostrzezenia",
		"import.xhtml, importbledy",
		"import.xhtml, importForm:plik_input",
		"import.xhtml, importForm:importuj",
		"import.xhtml, importForm:importTak",
		"import.xhtml, importForm:importNie",
		"import.xhtml, nazwaPlikuImportu",
		"eksport.xhtml, eksportmsgs",
		"eksport.xhtml, eksportmsgsbledy",
		"eksport.xhtml, eksportForm:eksport"
	})
	void testStalegoIdentyfikatora(String plik, String identyfikator) {
		otworz(plik);

		Assertions.assertEquals(1, strona.locator("[id='" + identyfikator + "']").count(),
				"Na stronie " + plik + " powinien być dokładnie jeden element o id " + identyfikator);
	}
}
