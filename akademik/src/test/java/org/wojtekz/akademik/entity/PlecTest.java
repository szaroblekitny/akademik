package org.wojtekz.akademik.entity;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** Testy kodów płci zapisywanych w bazie: {@link Plec#getCode()} i {@link Plec#fromCode(String)}. */
class PlecTest {

	/** W bazie płeć to jedna litera: K albo M. */
	@Test
	void testKodow() {
		Assertions.assertEquals("K", Plec.KOBIETA.getCode());
		Assertions.assertEquals("M", Plec.MEZCZYZNA.getCode());
	}

	/** Kody zapisywane w bazie zamieniają się na właściwe wartości. */
	@Test
	void testZnanychKodow() {
		Assertions.assertEquals(Plec.KOBIETA, Plec.fromCode("K"));
		Assertions.assertEquals(Plec.MEZCZYZNA, Plec.fromCode("M"));
	}

	/** Dawne długie napisy nie są już kodami płci. */
	@Test
	void testDawnychNapisow() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> Plec.fromCode("Kobieta"));
		Assertions.assertThrows(IllegalArgumentException.class, () -> Plec.fromCode("Mezczyzna"));
	}

	/** Każda wartość zamienia się na kod i z powrotem na siebie. */
	@Test
	void testKoduWObieStrony() {
		for (Plec plec : Plec.values()) {
			Assertions.assertEquals(plec, Plec.fromCode(plec.getCode()));
		}
	}

	/**
	 * Nieznany napis to zły argument, a nie nieobsługiwana operacja; komunikat podaje
	 * błędną wartość, żeby dało się ją znaleźć w bazie.
	 */
	@Test
	void testNieznanegoKodu() {
		IllegalArgumentException wyjatek = Assertions.assertThrows(IllegalArgumentException.class,
				() -> Plec.fromCode("Inna"));

		Assertions.assertTrue(wyjatek.getMessage().contains("Inna"),
				"----> komunikat powinien podać błędną wartość: " + wyjatek.getMessage());
	}
}
