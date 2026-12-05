package org.wojtekz.akademik.entity;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** Testy {@link Plec#fromCode(String)} (punkt C5 audytu po Etapie 2). */
class PlecTest {

	/** Napisy zapisywane w bazie zamieniają się na właściwe wartości. */
	@Test
	void testZnanychKodow() {
		Assertions.assertEquals(Plec.KOBIETA, Plec.fromCode("Kobieta"));
		Assertions.assertEquals(Plec.MEZCZYZNA, Plec.fromCode("Mezczyzna"));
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
