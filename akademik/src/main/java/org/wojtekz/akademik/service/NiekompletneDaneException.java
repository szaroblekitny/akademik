package org.wojtekz.akademik.service;

import java.util.List;

import org.wojtekz.akademik.entity.Student;

/**
 * Dane w bazie są niekompletne i nie da się z nich zrobić eksportu ani raportu,
 * np. student nie ma określonej płci, a schematy plików jej wymagają.
 * <p>
 * Komunikat jest przeznaczony dla użytkownika: mówi, co trzeba poprawić, więc podaje imiona
 * i nazwiska. Do logu służy {@link #getIdStudentow()}: same ID, bez danych osobowych
 * (punkt B3 audytu po Etapie 2).
 * Wyjątek jest niekontrolowany ({@code RuntimeException}), tak jak
 * {@code NieprawidlowyPlikException}.
 *
 * @author Wojciech Zaręba
 */
public class NiekompletneDaneException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	/** ID studentów, których dotyczy błąd; niezmienna lista, więc da się ją serializować. */
	private final List<Long> idStudentow;

	public NiekompletneDaneException(String komunikat) {
		this(komunikat, List.of());
	}

	private NiekompletneDaneException(String komunikat, List<Long> idStudentow) {
		super(komunikat);
		this.idStudentow = List.copyOf(idStudentow);
	}

	/**
	 * ID studentów, których dotyczy błąd, do zapisania w logu zamiast imion i nazwisk.
	 *
	 * @return niezmienna lista ID; pusta, gdy błąd nie dotyczy konkretnych studentów
	 */
	public List<Long> getIdStudentow() {
		return idStudentow;
	}

	/**
	 * Sprawdza, czy wszyscy studenci mają płeć, której wymagają schematy pliku danych
	 * i raportu. Wspólne dla eksportu i raportu, żeby komunikat był ten sam.
	 *
	 * @param bezPlci studenci z pustą płcią (z {@code findByPlecIsNull()})
	 * @throws NiekompletneDaneException gdy lista nie jest pusta
	 */
	public static void sprawdzPlec(List<Student> bezPlci) {
		if (!bezPlci.isEmpty()) {
			String kto = String.join(", ", bezPlci.stream()
					.map(student -> student.getImie() + " " + student.getNazwisko())
					.toList());
			throw new NiekompletneDaneException(
					"Brak określonej płci: " + kto + ". Popraw dane na ekranie Studenci.",
					bezPlci.stream().map(Student::getId).toList());
		}
	}
}
