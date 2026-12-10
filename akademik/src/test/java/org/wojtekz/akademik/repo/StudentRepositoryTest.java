package org.wojtekz.akademik.repo;

import java.util.List;

import javax.sql.DataSource;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.entity.Student;

import jakarta.validation.ConstraintViolationException;

@SpringJUnitConfig(classes = {TestConfiguration.class})
class StudentRepositoryTest {
	private static final Logger logg = LogManager.getLogger();
	private Student student;
	private StudentRepository studentRep;
	private PokojRepository pokojRep;
	private JdbcTemplate jdbc;
	private final static String KOWALSKA = "Kowalska";
	private final static String KASIA = "Kasia";
	
	@Autowired
	public void setStudentRep(StudentRepository studentRep) {
		this.studentRep = studentRep;
	}

	@Autowired
	public void setPokojRep(PokojRepository pokojRep) {
		this.pokojRep = pokojRep;
	}

	/** Zwykłe zapytania SQL do tej samej bazy: pokazują, co naprawdę jest w kolumnach. */
	@Autowired
	public void setDataSource(DataSource dataSource) {
		this.jdbc = new JdbcTemplate(dataSource);
	}

	@BeforeEach
	void before() {
		logg.debug("----->>> StudentRepository before method fired");
		student = new Student();
		student.setImie(KASIA);
		student.setNazwisko(KOWALSKA);
		student.setPlec(Plec.KOBIETA);
	}

	/** Sprzątanie po sobie, żeby pokój 101 z {@link #testFindByPokoj()} nie wchodził w drogę innym testom. */
	@AfterEach
	void after() {
		studentRep.deleteAll();
		pokojRep.deleteAll();
	}

	/**
	 * Metoda testuje tylko, czy zwracany obiekt nie jest nulem. Wśaściwie służy jedynie
	 * do przetestowania całego ciągu persystencji dla klasy Student. W tym teście
	 * zadnymi danymi się nie przejmujemy. Tak napradwdą sprawdzane jest, czy cokolwiek
	 * jest zwracane po przejściu wszystkich stopni połączenia z bazą danych. 
	 */
	@Test
	void findAllTest() {
		logg.trace("----->>> findAllTest leci");
		Assertions.assertNotNull(studentRep.findAll());
	}
	
	/**
	 * Metoda kasuje wszystkie rekordy, zapisuje naszego studenta do bazy
	 * i wyszukuje wszystkich studentów,
	 * co ma dać niepusty zbiór studentów
	 */
	@Test
	void zapiszIOdczytay() {
		logg.debug("----->>> zapiszIOdczytay method fired");
		
		studentRep.deleteAll();
		logg.trace("----->>> zapiszIOdczytay po deleteAll");
		studentRep.save(student);
		logg.trace("----->>> zapiszIOdczytay po save student");
		List<Student> listaStudentow = studentRep.findAll();
		logg.trace("----->>> zapiszIOdczytay po findAll");
		Assertions.assertEquals(1, listaStudentow.size());
		Assertions.assertEquals(KASIA, listaStudentow.get(0).getImie());
		Assertions.assertEquals(Plec.KOBIETA, listaStudentow.get(0).getPlec());
	}
	
	@Test
	void testFindByName() {
		logg.trace("----->>> testFindByName leci");
		studentRep.save(student);
		List<Student> listaStudentow = studentRep.findByName(KOWALSKA);
		Assertions.assertEquals(KASIA, listaStudentow.get(0).getImie());
		studentRep.deleteAll();
	}
	
	/**
	 * Test wyszukiwania po numerze pokoju.
	 */
	@Test
	void testFindByPokoj () {
		logg.trace("----->>> testFindByPokoj leci");
		Pokoj zamieszkaly = new Pokoj();
		zamieszkaly.setLiczbaMiejsc(2);
		zamieszkaly.setNumerPokoju("101");
		// najpierw pokój bez mieszkańców: zapis pokoju z niezapisanym studentem na liście
		// szuka tego studenta w bazie
		pokojRep.save(zamieszkaly);
		zamieszkaly.zakwateruj(student);
		studentRep.save(student);
		List<Student> ciZPokoju = studentRep.findByPokoj(zamieszkaly);
		Assertions.assertEquals(KASIA, ciZPokoju.get(0).getImie());
	}
	
	/**
	 * Zwykły odczyt studenta nie pobiera jego pokoju: w polu jest tylko zastępnik (proxy)
	 * znający ID, a sam pokój Hibernate doczyta dopiero na żądanie. Tak samo przy odczycie
	 * jednego studenta i całej listy.
	 */
	@Test
	void testPokojuNaZadanie() {
		Pokoj zamieszkaly = nowyPokoj("101", 2);
		pokojRep.save(zamieszkaly);
		zamieszkaly.zakwateruj(student);
		long id = studentRep.save(student).getId();

		Student zBazy = studentRep.findById(id).orElseThrow();
		Student zListy = studentRep.findAll().get(0);

		Assertions.assertAll(
				() -> Assertions.assertNotNull(zBazy.getPokoj(), "Student powinien mieć pokój"),
				() -> Assertions.assertFalse(Hibernate.isInitialized(zBazy.getPokoj()),
						"Pokój nie powinien być pobrany razem ze studentem"),
				() -> Assertions.assertNotNull(zListy.getPokoj(), "Student z listy powinien mieć pokój"),
				() -> Assertions.assertFalse(Hibernate.isInitialized(zListy.getPokoj()),
						"Pokój nie powinien być pobrany razem z listą studentów"));
	}

	/** {@link StudentRepository#wszyscyZPokojami()} pobiera pokoje od razu, a studenci bez pokoju też są w wyniku. */
	@Test
	void testWszystkichZPokojami() {
		Pokoj zamieszkaly = nowyPokoj("101", 2);
		pokojRep.save(zamieszkaly);
		zamieszkaly.zakwateruj(student);
		studentRep.save(student);
		studentRep.save(nowyStudent("Piotr", "Nowak", Plec.MEZCZYZNA));

		List<Student> studenci = studentRep.wszyscyZPokojami();

		Student kasia = studenci.stream().filter(zBazy -> KASIA.equals(zBazy.getImie())).findFirst().orElseThrow();
		Student piotr = studenci.stream().filter(zBazy -> "Piotr".equals(zBazy.getImie())).findFirst().orElseThrow();
		Assertions.assertAll(
				() -> Assertions.assertEquals(2, studenci.size(), "W wyniku powinni być obaj studenci"),
				() -> Assertions.assertTrue(Hibernate.isInitialized(kasia.getPokoj()),
						"Pokój powinien być pobrany razem ze studentem"),
				() -> Assertions.assertEquals("101", kasia.getPokoj().getNumerPokoju()),
				() -> Assertions.assertNull(piotr.getPokoj(), "Student bez pokoju nie powinien go dostać"));
	}

	/**
	 * ID nadaje baza: dwaj nowi studenci zapisani bez {@code setId} dostają różne ID
	 * większe od zera i obaj trafiają do bazy.
	 */
	@Test
	void testNadawaniaId() {
		studentRep.deleteAllInBatch();
		Student pierwszy = nowyStudent("Anna", "Nowak", Plec.KOBIETA);
		Student drugi = nowyStudent("Piotr", "Nowak", Plec.MEZCZYZNA);

		try {
			Student zapisanyPierwszy = studentRep.save(pierwszy);
			Student zapisanyDrugi = studentRep.save(drugi);

			Assertions.assertAll(
					() -> Assertions.assertEquals(2, studentRep.count(), "Obaj studenci powinni być w bazie"),
					() -> Assertions.assertTrue(zapisanyPierwszy.getId() > 0, "ID powinno być większe od zera"),
					() -> Assertions.assertTrue(zapisanyDrugi.getId() > 0, "ID powinno być większe od zera"),
					() -> Assertions.assertNotEquals(zapisanyPierwszy.getId(), zapisanyDrugi.getId(),
							"Każdy student powinien dostać inne ID"));
		} finally {
			// sprzątanie także po nieudanym zapisie, żeby nie psuć innych testów;
			// deleteAllInBatch, bo deleteAll pomija encje z id = 0 (uznaje je za niezapisane)
			studentRep.deleteAllInBatch();
		}
	}

	/**
	 * Baza odrzuca studenta bez imienia, bez względu na to, którędy przyszedł zapis.
	 * Ograniczenia bazy sprawdzają zwykłe zapytania SQL: encję z błędem odrzuciłby
	 * walidator, zanim zapis dotarłby do bazy ({@link #testWalidacjiPrzedZapisem()}).
	 */
	@Test
	void testStudentaBezImienia() {
		odrzucaWstawienie(null, "Nowak", "K");
	}

	@Test
	void testStudentaBezNazwiska() {
		odrzucaWstawienie("Anna", null, "K");
	}

	/** Student bez płci nie trafiłby ani do kobiet, ani do mężczyzn, więc baza go nie przyjmuje. */
	@Test
	void testStudentaBezPlci() {
		odrzucaWstawienie("Gerwazy", "Kapuściński", null);
	}

	/** Hibernate sprawdza encję walidatorem przed zapisem, więc błędny student nie dociera do bazy. */
	@Test
	void testWalidacjiPrzedZapisem() {
		Student bezImienia = nowyStudent(null, "Nowak", Plec.KOBIETA);

		Assertions.assertThrows(ConstraintViolationException.class, () -> studentRep.saveAndFlush(bezImienia));
		Assertions.assertEquals(0, studentRep.count(), "Błędny student nie powinien trafić do bazy");
	}

	/** Imię i nazwisko o największej dozwolonej długości mieszczą się w bazie w całości. */
	@Test
	void testNajdluzszegoImieniaINazwiska() {
		String najdluzsze = "a".repeat(Student.MAKS_DLUGOSC_IMIENIA_NAZWISKA);
		Student dlugi = nowyStudent(najdluzsze, najdluzsze, Plec.MEZCZYZNA);

		long id = studentRep.saveAndFlush(dlugi).getId();

		Student zBazy = studentRep.findById(id).orElseThrow();
		Assertions.assertEquals(najdluzsze, zBazy.getImie());
		Assertions.assertEquals(najdluzsze, zBazy.getNazwisko());
	}

	@Test
	void testZaDlugiegoImienia() {
		odrzucaWstawienie("a".repeat(Student.MAKS_DLUGOSC_IMIENIA_NAZWISKA + 1), "Nowak", "K");
	}

	@Test
	void testZaDlugiegoNazwiska() {
		odrzucaWstawienie("Anna", "a".repeat(Student.MAKS_DLUGOSC_IMIENIA_NAZWISKA + 1), "K");
	}

	/** W kolumnie płci zapisuje się jednoliterowy kod, a nie nazwa. */
	@Test
	void testKoduPlciWBazie() {
		long id = studentRep.saveAndFlush(nowyStudent("Anna", "Nowak", Plec.KOBIETA)).getId();

		Assertions.assertEquals("K", jdbc.queryForObject("SELECT plec FROM student WHERE id = ?", String.class, id));
	}

	/**
	 * Baza przyjmuje tylko kody K i M, także przy zapisie z pominięciem aplikacji.
	 * Wiersz wstawiony mimo to test usuwa sam: sprzątanie przez repozytorium wczytuje
	 * encje, a nieznanego kodu nie da się zamienić na płeć.
	 */
	@Test
	void testNieznanegoKoduPlci() {
		try {
			Assertions.assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
					"INSERT INTO student (id, imie, nazwisko, plec) VALUES (-1, 'Anna', 'Nowak', 'X')"));
		} finally {
			jdbc.update("DELETE FROM student WHERE id = -1");
		}
	}

	/**
	 * Sprawdza, że baza odrzuca wiersz studenta wstawiany zwykłym SQL, z pominięciem encji.
	 * Wiersz, który mimo to wszedłby do bazy, test usuwa sam.
	 */
	private void odrzucaWstawienie(String imie, String nazwisko, String kodPlci) {
		try {
			Assertions.assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
					"INSERT INTO student (id, imie, nazwisko, plec) VALUES (-1, ?, ?, ?)", imie, nazwisko, kodPlci));
		} finally {
			jdbc.update("DELETE FROM student WHERE id = -1");
		}
	}

	private static Student nowyStudent(String imie, String nazwisko, Plec plec) {
		Student nowy = new Student();
		nowy.setImie(imie);
		nowy.setNazwisko(nazwisko);
		nowy.setPlec(plec);
		return nowy;
	}

	private static Pokoj nowyPokoj(String numer, int miejsc) {
		Pokoj nowy = new Pokoj();
		nowy.setNumerPokoju(numer);
		nowy.setLiczbaMiejsc(miejsc);
		return nowy;
	}

}
