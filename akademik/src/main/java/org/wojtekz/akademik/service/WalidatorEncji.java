package org.wojtekz.akademik.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Component;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/**
 * Sprawdza encje według reguł z adnotacji na ich polach (np. {@code @NotBlank},
 * {@code @Max}) i zwraca błędy jako komunikaty dla użytkownika.
 * <p>
 * Same reguły i ich komunikaty są w encjach, a sprawdza je Hibernate Validator
 * (implementacja Jakarta Validation) za interfejsem {@link Validator}. Ta klasa dokłada
 * tylko stałą kolejność komunikatów: walidator zwraca błędy jako zbiór bez określonej
 * kolejności, a na ekranie i w testach mają być zawsze takie same.
 *
 * @author Wojciech Zaręba
 */
@Component
public class WalidatorEncji {

	private final Validator walidator;

	public WalidatorEncji(Validator walidator) {
		this.walidator = walidator;
	}

	/**
	 * Sprawdza obiekt według adnotacji na jego polach.
	 *
	 * @param obiekt sprawdzany obiekt, np. nowy pokój przed zapisem
	 * @return komunikaty błędów w stałej kolejności (według nazwy pola, potem treści);
	 *         pusta lista, gdy obiekt jest poprawny
	 */
	public List<String> bledy(Object obiekt) {
		return walidator.validate(obiekt).stream()
				.sorted(Comparator.comparing((ConstraintViolation<Object> blad) -> blad.getPropertyPath().toString())
						.thenComparing(ConstraintViolation::getMessage))
				.map(ConstraintViolation::getMessage)
				.toList();
	}
}
