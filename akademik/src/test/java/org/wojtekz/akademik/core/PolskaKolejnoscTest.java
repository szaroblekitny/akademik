package org.wojtekz.akademik.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** Testy {@link PolskaKolejnosc} (punkt C3 audytu po Etapie 2). */
class PolskaKolejnoscTest {

	/** „Ś” stoi po „S”, a nie za „Z”, jak przy porównaniu kodów znaków. */
	@Test
	void testPolskiejKolejnosciLiter() {
		List<String> nazwiska = new ArrayList<>(List.of("Zając", "Ślusarz", "Sowa"));

		nazwiska.sort(PolskaKolejnosc.napisow());

		Assertions.assertEquals(List.of("Sowa", "Ślusarz", "Zając"), nazwiska);
	}

	/** Brak wartości (np. student bez pokoju) idzie na koniec, bez NullPointerException. */
	@Test
	void testNullNaKoncu() {
		List<String> numery = new ArrayList<>(Arrays.asList(null, "102", "101"));

		numery.sort(PolskaKolejnosc.napisow());

		Assertions.assertEquals(Arrays.asList("101", "102", null), numery);
	}
}
