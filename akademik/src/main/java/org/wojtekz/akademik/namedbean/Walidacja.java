package org.wojtekz.akademik.namedbean;

import java.util.Comparator;
import java.util.List;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/**
 * Zamienia błędy walidacji encji na komunikaty dla użytkownika.
 */
final class Walidacja {

	private Walidacja() {
	}

	/**
	 * Sprawdza obiekt walidatorem według adnotacji na jego polach.
	 *
	 * @param walidator walidator Jakarta Validation
	 * @param obiekt sprawdzany obiekt, np. nowy pokój przed zapisem
	 * @return komunikaty błędów w stałej kolejności (według nazwy pola); pusta lista,
	 *         gdy obiekt jest poprawny
	 */
	static List<String> komunikaty(Validator walidator, Object obiekt) {
		// walidator zwraca zbiór bez określonej kolejności, a komunikaty mają się
		// wyświetlać zawsze tak samo
		return walidator.validate(obiekt).stream()
				.sorted(Comparator.comparing((ConstraintViolation<Object> blad) -> blad.getPropertyPath().toString())
						.thenComparing(ConstraintViolation::getMessage))
				.map(ConstraintViolation::getMessage)
				.toList();
	}
}
