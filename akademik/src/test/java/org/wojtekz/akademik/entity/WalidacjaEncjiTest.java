package org.wojtekz.akademik.entity;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/**
 * Reguły poprawności zapisane adnotacjami na encjach, sprawdzane samym walidatorem,
 * bez bazy i bez Springa. Każdy błędny przypadek ma dokładnie jeden komunikat,
 * taki jak na ekranie.
 */
class WalidacjaEncjiTest {

	private static final String PODAJ_NUMER = "Podaj numer pokoju";
	private static final String ZA_DLUGI_NUMER = "Numer pokoju może mieć najwyżej 5 znaków";
	private static final String LICZBA_MIEJSC = "Liczba miejsc musi wynosić od 1 do 20";
	private static final String PODAJ_IMIE = "Podaj imię studenta";
	private static final String PODAJ_NAZWISKO = "Podaj nazwisko studenta";
	private static final String ZA_DLUGIE_IMIE = "Imię może mieć najwyżej 500 znaków";
	private static final String ZA_DLUGIE_NAZWISKO = "Nazwisko może mieć najwyżej 500 znaków";
	private static final String WYBIERZ_PLEC = "Wybierz płeć studenta";

	private static final String NAJDLUZSZY_NAPIS = "a".repeat(Student.MAKS_DLUGOSC_IMIENIA_NAZWISKA);
	private static final String ZA_DLUGI_NAPIS = NAJDLUZSZY_NAPIS + "a";

	private static ValidatorFactory fabryka;
	private static Validator walidator;

	@BeforeAll
	static void utworzWalidator() {
		fabryka = Validation.buildDefaultValidatorFactory();
		walidator = fabryka.getValidator();
	}

	@AfterAll
	static void zamknijWalidator() {
		fabryka.close();
	}

	/** Granice: najkrótszy i najdłuższy numer, najmniejsza i największa liczba miejsc. */
	@ParameterizedTest
	@CsvSource({"1, 1", "12345, 20"})
	void testPoprawnegoPokoju(String numer, int miejsc) {
		Assertions.assertEquals(Set.of(), komunikaty(pokoj(numer, miejsc)));
	}

	@ParameterizedTest
	@MethodSource("blednePokoje")
	void testBlednegoPokoju(String numer, int miejsc, String komunikat) {
		Assertions.assertEquals(Set.of(komunikat), komunikaty(pokoj(numer, miejsc)));
	}

	static Stream<Arguments> blednePokoje() {
		return Stream.of(
				Arguments.of(null, 2, PODAJ_NUMER),
				Arguments.of("   ", 2, PODAJ_NUMER),
				Arguments.of("123456", 2, ZA_DLUGI_NUMER),
				Arguments.of("101", 0, LICZBA_MIEJSC),
				Arguments.of("101", Pokoj.MAKS_LICZBA_MIEJSC + 1, LICZBA_MIEJSC));
	}

	/** Imię i nazwisko o największej dozwolonej długości. */
	@Test
	void testPoprawnegoStudenta() {
		Assertions.assertEquals(Set.of(), komunikaty(student(NAJDLUZSZY_NAPIS, NAJDLUZSZY_NAPIS, Plec.KOBIETA)));
	}

	@ParameterizedTest
	@MethodSource("bledniStudenci")
	void testBlednegoStudenta(String imie, String nazwisko, Plec plec, String komunikat) {
		Assertions.assertEquals(Set.of(komunikat), komunikaty(student(imie, nazwisko, plec)));
	}

	static Stream<Arguments> bledniStudenci() {
		return Stream.of(
				Arguments.of(null, "Nowak", Plec.KOBIETA, PODAJ_IMIE),
				Arguments.of("   ", "Nowak", Plec.KOBIETA, PODAJ_IMIE),
				Arguments.of("Anna", null, Plec.KOBIETA, PODAJ_NAZWISKO),
				Arguments.of("Anna", "", Plec.KOBIETA, PODAJ_NAZWISKO),
				Arguments.of(ZA_DLUGI_NAPIS, "Nowak", Plec.KOBIETA, ZA_DLUGIE_IMIE),
				Arguments.of("Anna", ZA_DLUGI_NAPIS, Plec.KOBIETA, ZA_DLUGIE_NAZWISKO),
				Arguments.of("Anna", "Nowak", null, WYBIERZ_PLEC));
	}

	private static <T> Set<String> komunikaty(T obiekt) {
		return walidator.validate(obiekt).stream()
				.map(ConstraintViolation::getMessage)
				.collect(Collectors.toSet());
	}

	private static Pokoj pokoj(String numer, int miejsc) {
		Pokoj nowy = new Pokoj();
		nowy.setNumerPokoju(numer);
		nowy.setLiczbaMiejsc(miejsc);
		return nowy;
	}

	private static Student student(String imie, String nazwisko, Plec plec) {
		Student nowy = new Student();
		nowy.setImie(imie);
		nowy.setNazwisko(nazwisko);
		nowy.setPlec(plec);
		return nowy;
	}
}
