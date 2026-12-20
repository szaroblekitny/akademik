package org.wojtekz.akademik.core;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;

/**
 * Kroki 3.1 i 3.2 planu: przypadki, w których miejsc wystarcza dla wszystkich, a algorytm
 * sprzed kroku 3.2 części studentów nie kwaterował. Brał pokoje w kolejności z bazy: najpierw
 * kwaterował kobiety, potem mężczyzn w kolejnych pokojach, więc wynik zależał od kolejności
 * pokoi. Przypadki z dopiskiem „(padał)” nie przechodziły przy starym algorytmie.
 * <p>
 * Każdy przypadek podaje pojemności pokoi w kolejności ID (sekwencja nadaje pokojom rosnące ID
 * w kolejności zapisu, a {@code findAll()} bez {@code ORDER BY} zwraca je w HSQLDB w praktyce
 * według ID).
 * Po kwaterowaniu test sprawdza, że wszyscy mają pokój, a przy okazji, że żaden pokój nie
 * jest przepełniony i nie mieszkają w nim razem kobiety i mężczyźni.
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
// metody zmieniające dane wolno wołać tylko kierownikowi
@WithMockUser(roles = "KIEROWNIK")
class KwaterowanieTest {

	/**
	 * Jeden przypadek testu.
	 *
	 * @param opis nazwa przypadku w wynikach testów
	 * @param pokoje liczby miejsc w pokojach, w kolejności ID
	 * @param kobiet liczba kobiet
	 * @param mezczyzn liczba mężczyzn
	 */
	record Przypadek(String opis, List<Integer> pokoje, int kobiet, int mezczyzn) {
		@Override
		public String toString() {
			return opis;
		}
	}

	private Akademik akademik;
	private StudentRepository studentRepo;
	private PokojRepository pokojRepo;

	@Autowired
	void setAkademik(Akademik akademik) {
		this.akademik = akademik;
	}

	@Autowired
	void setStudentRepo(StudentRepository studentRepo) {
		this.studentRepo = studentRepo;
	}

	@Autowired
	void setPokojRepo(PokojRepository pokojRepo) {
		this.pokojRepo = pokojRepo;
	}

	/**
	 * Przypadki z kroków 3.1 i 3.2. Przy starym algorytmie te z dopiskiem „(padał)” w opisie
	 * nie przechodziły (sprawdzone symulacją: przykład 2 padał w 730 z 6930 różnych kolejności
	 * pokoi); pozostałe przechodziły i pilnują, żeby nowy algorytm nie zepsuł tego, co działało.
	 *
	 * @return przypadki testu
	 */
	static Stream<Przypadek> przypadki() {
		return Stream.of(
				// przykład 1: kobieta zajmuje duży pokój, trzech mężczyzn zostaje bez miejsca
				new Przypadek("przykład 1, duży pokój pierwszy (padał)", List.of(4, 1), 1, 4),
				new Przypadek("przykład 1, mały pokój pierwszy", List.of(1, 4), 1, 4),
				// przykład 2 (dane użytkownika, 24.11.2026): 20 miejsc na 19 osób
				new Przypadek("przykład 2, kolejność z planu",
						List.of(3, 3, 2, 2, 2, 2, 2, 1, 1, 1, 1), 9, 10),
				new Przypadek("przykład 2, jedynki pierwsze",
						List.of(1, 1, 1, 1, 2, 2, 2, 2, 2, 3, 3), 9, 10),
				// dziewiąta kobieta zajmuje sama pokój 3-osobowy, dla mężczyzn brakuje miejsca
				new Przypadek("przykład 2, dwójki, potem trójka (padał)",
						List.of(2, 2, 2, 2, 3, 2, 3, 1, 1, 1, 1), 9, 10),
				new Przypadek("przykład 2, jedynki, dwójki, trójka (padał)",
						List.of(1, 1, 1, 1, 2, 2, 3, 2, 2, 2, 3), 9, 10),
				// krok 3.2: tu zawodzi też heurystyka „liczniejsza grupa i największe pokoje
				// pierwsze” (5 + 4 dla jednej grupy, 3 + 3 = 6 miejsc na 7 osób);
				// mieszczą się wszyscy przy podziale 4 + 3 i 5 + 3
				new Przypadek("przykład 3, heurystyka zawodzi (padał)", List.of(5, 4, 3, 3), 7, 7));
	}

	/**
	 * Gdy miejsc brakuje, bez pokoju zostaje jak najmniej osób, bez względu na płeć. Jeden pokój
	 * 2-osobowy, jedna kobieta i dwóch mężczyzn: pokój dostają mężczyźni, a wynik mówi, ile osób
	 * zostało bez miejsca.
	 */
	@Test
	void testJakNajmniejOsobBezMiejsca() {
		zapiszDane(new Przypadek("brak miejsc", List.of(2), 1, 2));

		WynikKwaterowania wynik = akademik.zakwateruj();

		List<Student> studenci = studentRepo.findAll();
		long kobietWPokojach = studenci.stream()
				.filter(student -> student.getPlec() == Plec.KOBIETA && student.getPokoj() != null).count();
		long mezczyznWPokojach = studenci.stream()
				.filter(student -> student.getPlec() == Plec.MEZCZYZNA && student.getPokoj() != null).count();
		Assertions.assertAll(
				() -> Assertions.assertEquals(2, mezczyznWPokojach, "----> mężczyzn w pokojach"),
				() -> Assertions.assertEquals(0, kobietWPokojach, "----> kobiet w pokojach"),
				() -> Assertions.assertFalse(wynik.udane(), "----> nie wszyscy mają pokój"),
				() -> Assertions.assertEquals(1, wynik.niezakwaterowani(), "----> bez pokoju"),
				() -> Assertions.assertEquals("Bez miejsca zostało osób: 1 (kobiet: 1, mężczyzn: 0)",
						wynik.komunikat()));
	}

	@BeforeEach
	@AfterEach
	void wyczyscBaze() {
		studentRepo.deleteAll();
		pokojRepo.deleteAll();
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("przypadki")
	void testWszyscySieMieszcza(Przypadek przypadek) {
		zapiszDane(przypadek);

		WynikKwaterowania wynik = akademik.zakwateruj();

		// stan czytany na nowo z bazy: liczy się to, co algorytm zapisał
		List<Executable> sprawdzenia = new ArrayList<>();
		sprawdzenia.add(() -> Assertions.assertTrue(wynik.udane(), "----> " + wynik.komunikat()));
		sprawdzenia.add(() -> Assertions.assertEquals(0, wynik.niezakwaterowani(), "----> bez pokoju"));
		sprawdzenia.add(() -> Assertions.assertEquals("Kwaterowanie udane", wynik.komunikat()));
		for (Student student : studentRepo.findAll()) {
			sprawdzenia.add(() -> Assertions.assertNotNull(student.getPokoj(),
					"----> bez pokoju: " + student.getImie()));
		}
		for (Pokoj pokoj : pokojRepo.wszystkieZMieszkancami()) {
			List<Student> mieszkancy = pokoj.getZakwaterowani();
			sprawdzenia.add(() -> Assertions.assertTrue(mieszkancy.size() <= pokoj.getLiczbaMiejsc(),
					"----> przepełniony pokój " + pokoj.getNumerPokoju() + ": " + mieszkancy.size()
					+ " osób na " + pokoj.getLiczbaMiejsc() + " miejsc"));
			sprawdzenia.add(() -> Assertions.assertTrue(
					mieszkancy.stream().map(Student::getPlec).distinct().count() <= 1,
					"----> kobiety i mężczyźni razem w pokoju " + pokoj.getNumerPokoju()));
		}
		Assertions.assertAll(przypadek.opis(), sprawdzenia);
	}

	/**
	 * Pokoje dostają numery 1, 2, 3... w kolejności z przypadku; potem studenci, najpierw kobiety.
	 * ID nadaje sekwencja w kolejności zapisu.
	 */
	private void zapiszDane(Przypadek przypadek) {
		List<Pokoj> pokoje = new ArrayList<>();
		for (int ii = 0; ii < przypadek.pokoje().size(); ii++) {
			Pokoj pokoj = new Pokoj();
			pokoj.setNumerPokoju(String.valueOf(ii + 1));
			pokoj.setLiczbaMiejsc(przypadek.pokoje().get(ii));
			pokoje.add(pokoj);
		}
		pokojRepo.saveAll(pokoje);

		List<Student> studenci = new ArrayList<>();
		for (int ii = 1; ii <= przypadek.kobiet(); ii++) {
			studenci.add(student("Kobieta" + ii, Plec.KOBIETA));
		}
		for (int ii = 1; ii <= przypadek.mezczyzn(); ii++) {
			studenci.add(student("Mezczyzna" + ii, Plec.MEZCZYZNA));
		}
		studentRepo.saveAll(studenci);
	}

	private static Student student(String imie, Plec plec) {
		Student student = new Student();
		student.setImie(imie);
		student.setNazwisko("Testowy");
		student.setPlec(plec);
		return student;
	}
}
