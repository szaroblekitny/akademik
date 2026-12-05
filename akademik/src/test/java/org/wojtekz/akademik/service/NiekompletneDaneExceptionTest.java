package org.wojtekz.akademik.service;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.wojtekz.akademik.entity.Student;

/**
 * Testy {@link NiekompletneDaneException#sprawdzPlec(List)} (punkt B3 audytu po Etapie 2):
 * komunikat dla użytkownika podaje imiona i nazwiska, a do logu wyjątek niesie same ID,
 * żeby w logach nie było danych osobowych.
 */
class NiekompletneDaneExceptionTest {

	private static Student student(long id, String imie, String nazwisko) {
		Student student = new Student();
		student.setId(id);
		student.setImie(imie);
		student.setNazwisko(nazwisko);
		return student;
	}

	@Test
	void testIdStudentowBezPlci() {
		List<Student> bezPlci = List.of(
				student(7, "Gerwazy", "Kapuściński"),
				student(12, "Protazy", "Brzechalski"));

		NiekompletneDaneException blad = Assertions.assertThrows(NiekompletneDaneException.class,
				() -> NiekompletneDaneException.sprawdzPlec(bezPlci));

		Assertions.assertEquals(List.of(7L, 12L), blad.getIdStudentow(),
				"Wyjątek powinien nieść ID studentów bez płci");
		Assertions.assertTrue(blad.getMessage().contains("Gerwazy Kapuściński")
				&& blad.getMessage().contains("Protazy Brzechalski"),
				"Komunikat dla użytkownika powinien dalej podawać imiona i nazwiska, jest: "
						+ blad.getMessage());
	}

	@Test
	void testBezWyjatkuGdyWszyscyMajaPlec() {
		Assertions.assertDoesNotThrow(() -> NiekompletneDaneException.sprawdzPlec(List.of()));
	}
}
