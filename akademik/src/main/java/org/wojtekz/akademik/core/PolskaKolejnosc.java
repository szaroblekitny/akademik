package org.wojtekz.akademik.core;

import java.text.Collator;
import java.util.Comparator;
import java.util.Locale;

/**
 * Kolejność napisów według zasad języka polskiego, wspólna dla strony głównej
 * i raportu kwaterunku (punkt C3 audytu po Etapie 2; wcześniej każda z tych klas
 * budowała komparator sama).
 */
public final class PolskaKolejnosc {

	private PolskaKolejnosc() {
	}

	/**
	 * Komparator napisów według polskiego {@link Collator}: „Ś” stoi po „S”, a nie za „Z”,
	 * jak przy zwykłym {@code compareTo}, które porównuje kody znaków. {@code null}
	 * (np. numer pokoju studenta bez pokoju) idzie na koniec, zamiast powodować
	 * {@code NullPointerException}.
	 * <p>
	 * Przy każdym wywołaniu powstaje nowy komparator, bo {@code Collator} nie jest
	 * bezpieczny wielowątkowo; jednego komparatora można używać w obrębie jednego
	 * sortowania albo jednego żądania.
	 *
	 * @return nowy komparator napisów w polskiej kolejności, z {@code null} na końcu
	 */
	public static Comparator<String> napisow() {
		Collator polski = Collator.getInstance(Locale.forLanguageTag("pl"));
		return Comparator.nullsLast(polski::compare);
	}
}
