package org.wojtekz.akademik.namedbean;

import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.behavior.Behavior;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.primefaces.event.RowEditEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;
import org.wojtekz.akademik.service.StudentService;
import org.wojtekz.akademik.util.DaneTestowe;


/**
 * Test beana JSF wyświetlającego Studentów.
 * 
 * @author Wojciech Zaręba
 *
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
// metody zmieniające dane wolno wołać tylko kierownikowi
@WithMockUser(roles = "KIEROWNIK")
@WebAppConfiguration
class StudentBeanTest {
	private static final Logger logg = LogManager.getLogger();
	private final static String KLAPA = "Klapaucjusz";
	private final static String SMIESZNY = "Śmieszny";
	
	private transient StudentBean studentBean;
	private transient DaneTestowe daneTestowe;
	private transient StudentRepository studentRepo;
	private transient PokojRepository pokojRepo;
	
	private transient Messagesy komunikaty;
	private transient Nawigacja nawigacja;
	private transient UIComponent component;
	private transient Behavior behavior;
	private transient Student student;
	
	@Autowired
	public void setStudentRepo(StudentRepository studentRepo) {
		this.studentRepo = studentRepo;
	}

	@Autowired
	public void setPokojRepo(PokojRepository pokojRepo) {
		this.pokojRepo = pokojRepo;
	}
	
	@Autowired
	public void setStudentBean(StudentBean studentBean) {
		logg.debug("-------> setStudentBean");
		this.studentBean = studentBean;
	}

	@Autowired
	public void setDaneTestowe(DaneTestowe daneTestowe) {
		this.daneTestowe = daneTestowe;
	}


	@BeforeEach
	void setUp() throws Exception {
		logg.debug("------+> setUp");
		
		// sprawdzenie, czy nie zostały pokoje z poprzedniego testu
		// i ewentualne kasowanie
		List<Pokoj> pokoje;
		long ile = pokojRepo.count();
		if (ile > 0L) {
			pokoje = pokojRepo.findAll();
			logg.trace("Mamy pokoje ---------+> {}", Arrays.toString(pokoje.toArray()));
			studentRepo.deleteAll();
			pokojRepo.deleteAll();
		}

		komunikaty = mock(Messagesy.class);
		component = mock(UIComponent.class);
		behavior = mock(Behavior.class);
		studentBean.setMessagesy(komunikaty);
		nawigacja = mock(Nawigacja.class);
		studentBean.setNawigacja(nawigacja);

		daneTestowe.wrzucTrocheDanychDoBazy();
		
		student = new Student();
		student.setImie(KLAPA);
		student.setNazwisko(SMIESZNY);
		student.setPlec(Plec.MEZCZYZNA);
		logg.debug("------+> koniec setUp");
	}

	@AfterEach
	void tearDown() throws Exception {
		studentRepo.deleteAll();
		pokojRepo.deleteAll();
		
	}


	@Test
	void testOnRowEdit() {
		logg.debug("===========> testOnRowEdit");
		// edytować można tylko wiersz, który już jest w bazie
		studentRepo.save(student);
		studentBean.onRowEdit(new RowEditEvent<Student>(component, behavior, student));
		verify(komunikaty).addMessage("Edycja studenta",
				"Zapisany Student [id=" + student.getId() + ", imie=" + KLAPA
				+ ", nazwisko=" + SMIESZNY + ", plec=MEZCZYZNA, nr pokoju=niezakw.]");
		Optional<Student> sprStudent = studentRepo.findById(student.getId());
		Assertions.assertTrue(sprStudent.isPresent());
		Assertions.assertEquals(KLAPA, sprStudent.get().getImie());
	}

	@Test
	void testOnRowCancel() {
		logg.debug("===========> testOnRowCancel");
		studentBean.onRowCancel(new RowEditEvent<Student>(component, behavior, student));
		verify(komunikaty).addMessage("Edycja anulowana", String.valueOf(student.getId()));
	}

	/**
	 * Błąd zgłoszony 11.11.2026: formularz pozwalał dodać studenta bez wybranej płci,
	 * a taki student psuje kwaterowanie, eksport i raporty. Ma nie trafić do bazy,
	 * a ekran ma dostać komunikat błędu.
	 */
	@Test
	void testDodaniaStudentaBezPlci() {
		studentBean.getStudenci();
		long przed = studentRepo.count();
		studentBean.setImie("Gerwazy");
		studentBean.setNazwisko("Kapuściński");
		studentBean.setPlec(null);

		studentBean.onAddNew();

		Assertions.assertEquals(przed, studentRepo.count(), "Student bez płci nie może trafić do bazy");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Tworzenie"), contains("płeć"), isNull());
	}

	/**
	 * Błąd zgłoszony 11.11.2026: dało się zapisać studenta bez imienia albo nazwiska.
	 * Same spacje też się nie liczą: schemat pliku danych ({@code xs:token}) usuwa je
	 * i wymaga co najmniej jednego znaku, więc taki student psułby potem eksport.
	 */
	@Test
	void testDodaniaStudentaBezImienia() {
		studentBean.getStudenci();
		long przed = studentRepo.count();
		studentBean.setImie(null);
		studentBean.setNazwisko("Kapuściński");
		studentBean.setPlec(Plec.MEZCZYZNA);

		studentBean.onAddNew();

		Assertions.assertEquals(przed, studentRepo.count(), "Student bez imienia nie może trafić do bazy");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Tworzenie"), contains("imię"), isNull());
	}

	@Test
	void testDodaniaStudentaBezNazwiska() {
		studentBean.getStudenci();
		long przed = studentRepo.count();
		studentBean.setImie("Gerwazy");
		studentBean.setNazwisko("   ");
		studentBean.setPlec(Plec.MEZCZYZNA);

		studentBean.onAddNew();

		Assertions.assertEquals(przed, studentRepo.count(), "Student z samymi spacjami w nazwisku nie może trafić do bazy");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Tworzenie"), contains("nazwisko"), isNull());
	}

	/** Student dodany do pustej bazy dostaje ID z sekwencji, także na liście beana. */
	@Test
	void testDodaniaPierwszegoStudentaDoPustejBazy() {
		studentRepo.deleteAll();
		studentBean.wczytaj();
		studentBean.setImie("Gerwazy");
		studentBean.setNazwisko("Kapuściński");
		studentBean.setPlec(Plec.MEZCZYZNA);

		studentBean.onAddNew();

		Assertions.assertEquals(1, studentRepo.count(), "Student powinien trafić do bazy");
		Assertions.assertTrue(studentRepo.findByName("Kapuściński").get(0).getId() > 0,
				"Student w bazie powinien mieć ID z sekwencji");
		Assertions.assertTrue(studentBean.getStudenci().get(0).getId() > 0,
				"Student na liście beana powinien mieć ID z bazy");
	}

	/** To samo przy edycji wiersza: pusty wpis nie nadpisuje danych w bazie. */
	@Test
	void testEdycjiStudentaBezNazwiska() {
		studentRepo.save(student);
		student.setNazwisko("");

		studentBean.onRowEdit(new RowEditEvent<Student>(component, behavior, student));

		Assertions.assertEquals(SMIESZNY, studentRepo.findById(student.getId()).get().getNazwisko(),
				"Puste nazwisko nie może nadpisać studenta w bazie");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Edycja studenta"), contains("nazwisko"), isNull());
	}

	/**
	 * Zakwaterowanego studenta nie da się edytować: zmiana danych nie trafia do bazy,
	 * a student zostaje w swoim pokoju. Dawniej edycja po cichu go wymeldowywała.
	 */
	@Test
	void testEdycjiZakwaterowanegoStudenta() {
		Pokoj pokoj = new Pokoj();
		pokoj.setNumerPokoju("777");
		pokoj.setLiczbaMiejsc(2);
		pokojRepo.save(pokoj);
		student.setPokoj(pokoj);
		studentRepo.save(student);
		Student edytowany = studentRepo.findById(student.getId()).get();
		edytowany.setNazwisko("Zmieniony");

		studentBean.onRowEdit(new RowEditEvent<Student>(component, behavior, edytowany));

		Student wBazie = studentRepo.findById(student.getId()).get();
		Assertions.assertEquals(SMIESZNY, wBazie.getNazwisko(),
				"Zmiana zakwaterowanego studenta nie może trafić do bazy");
		Assertions.assertNotNull(wBazie.getPokoj(), "Student ma zostać w pokoju");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Edycja studenta"),
				contains("zakwaterowan"), isNull());
	}

	/**
	 * Lista na stronie studentów: według nazwisk i imion, bez względu na pokój, więc
	 * kwaterowanie nie zmienia kolejności wierszy. Dane są dobrane tak, żeby wychwycić
	 * trzy błędy:
	 * <ul>
	 * <li>kolejność ID (jak w {@code findAll()}) jest inna niż oczekiwana;</li>
	 * <li>porządek według pokoi postawiłby studentów z pokojami przed „Łoś” i „Mak”;</li>
	 * <li>zwykłe {@code String.compareTo} porównuje kody znaków, więc postawiłoby
	 *     „Tarka” przed „Świerk” i „Mak” przed „Łoś”; polska kolejność liter
	 *     ({@code Collator}) daje odwrotnie.</li>
	 * </ul>
	 */
	@Test
	void testKolejnosciStudentow() {
		studentRepo.deleteAll();
		pokojRepo.deleteAll();
		Pokoj pokoj102 = pokoj("102");
		Pokoj pokoj101 = pokoj("101");
		pokojRepo.saveAll(List.of(pokoj102, pokoj101));
		studentRepo.saveAll(List.of(
				student("Jan", "Zając", pokoj102),
				student("Ewa", "Tarka", pokoj101),
				student("Adam", "Mak", null),
				student("Piotr", "Świerk", pokoj101),
				student("Olek", "Łoś", null)));

		studentBean.wczytaj();

		Assertions.assertEquals(List.of("Łoś", "Mak", "Świerk", "Tarka", "Zając"),
				studentBean.getStudenci().stream().map(Student::getNazwisko).toList());
	}

	/** Strona czyta numer pokoju po zamknięciu transakcji, więc pokój ma przyjść razem ze studentem. */
	@Test
	void testPokojuWczytanegoZeStudentem() {
		Pokoj pokoj = pokoj("777");
		pokojRepo.save(pokoj);
		student.setPokoj(pokoj);
		studentRepo.save(student);

		studentBean.wczytaj();

		Assertions.assertTrue(Hibernate.isInitialized(zListy(student.getId()).getPokoj()),
				"Pokój studenta powinien być wczytany razem z listą");
	}

	private static Pokoj pokoj(String numer) {
		Pokoj pokoj = new Pokoj();
		pokoj.setNumerPokoju(numer);
		pokoj.setLiczbaMiejsc(3);
		return pokoj;
	}

	private static Student student(String imie, String nazwisko, Pokoj pokoj) {
		Student student = new Student();
		student.setImie(imie);
		student.setNazwisko(nazwisko);
		student.setPlec(Plec.MEZCZYZNA);
		student.setPokoj(pokoj);
		return student;
	}

	/** Ktoś zmienił studenta po wczytaniu listy: komunikat, a lista pokazuje to, co jest w bazie. */
	@Test
	void testEdycjiNieaktualnegoStudenta() {
		studentRepo.save(student);
		studentBean.wczytaj();
		Student edytowany = zListy(student.getId());
		zmienNazwisko(student.getId(), "Poprawiony");
		edytowany.setNazwisko("Nadpisany");

		studentBean.onRowEdit(new RowEditEvent<Student>(component, behavior, edytowany));

		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Edycja studenta"),
				contains("Ktoś w międzyczasie"), isNull());
		verify(nawigacja).odswiezStroneOdRazu();
		Assertions.assertEquals("Poprawiony", studentRepo.findById(student.getId()).get().getNazwisko());
		Assertions.assertEquals("Poprawiony", zListy(student.getId()).getNazwisko());
	}

	/** Tak samo przy kasowaniu: student zostaje, a użytkownik widzi jego nowe dane. */
	@Test
	void testUsunieciaNieaktualnegoStudenta() {
		studentRepo.save(student);
		studentBean.wczytaj();
		studentBean.setWybranyStudent(zListy(student.getId()));
		zmienNazwisko(student.getId(), "Poprawiony");

		studentBean.deleteStudent();

		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Usunięcie"),
				contains("Ktoś w międzyczasie"), isNull());
		Assertions.assertTrue(studentRepo.findById(student.getId()).isPresent(), "Zmieniony student nie może zniknąć");
		Assertions.assertEquals("Poprawiony", zListy(student.getId()).getNazwisko());
	}

	/**
	 * Ktoś trzyma blokadę na studencie i baza przerwała czekanie: komunikat i odświeżenie strony,
	 * a nie strona błędu. Dane się jeszcze nie zmieniły, więc komunikat jest inny niż przy konflikcie.
	 */
	@Test
	void testEdycjiPrzyCudzejBlokadzie() {
		StudentService zablokowana = mock(StudentService.class);
		when(zablokowana.zmien(any())).thenThrow(new CannotAcquireLockException("blokada testowa"));
		studentBean.setStudentService(zablokowana);

		Assertions.assertDoesNotThrow(
				() -> studentBean.onRowEdit(new RowEditEvent<Student>(component, behavior, new Student())));

		verify(komunikaty).addMessage(FacesMessage.SEVERITY_ERROR, "Edycja studenta",
				"Ktoś właśnie zmienia te dane. Spróbuj ponownie za chwilę.", null);
		verify(nawigacja).odswiezStroneOdRazu();
	}

	/** Tak samo przy kasowaniu. */
	@Test
	void testUsunieciaPrzyCudzejBlokadzie() {
		StudentService zablokowana = mock(StudentService.class);
		when(zablokowana.usun(any())).thenThrow(new CannotAcquireLockException("blokada testowa"));
		studentBean.setStudentService(zablokowana);
		studentBean.setWybranyStudent(new Student());

		Assertions.assertDoesNotThrow(() -> studentBean.deleteStudent());

		verify(komunikaty).addMessage(FacesMessage.SEVERITY_ERROR, "Usunięcie",
				"Ktoś właśnie zmienia te dane. Spróbuj ponownie za chwilę.", null);
		verify(nawigacja).odswiezStroneOdRazu();
	}

	/** Dwie edycje tego samego wiersza bez odświeżenia strony: własna wcześniejsza zmiana to nie konflikt. */
	@Test
	void testDwochEdycjiPodRzad() {
		studentRepo.save(student);
		studentBean.wczytaj();
		for (String nazwisko : List.of("Pierwszy", "Drugi")) {
			Student edytowany = zListy(student.getId());
			edytowany.setNazwisko(nazwisko);
			studentBean.onRowEdit(new RowEditEvent<Student>(component, behavior, edytowany));
		}

		verify(komunikaty, never()).addMessage(eq(FacesMessage.SEVERITY_ERROR), any(), any(), any());
		Assertions.assertEquals("Drugi", studentRepo.findById(student.getId()).get().getNazwisko());
	}

	/** Zmiana zrobiona przez kogoś innego: rekord wczytany z bazy, zmieniony i zapisany osobno. */
	private void zmienNazwisko(long id, String nazwisko) {
		Student zBazy = studentRepo.findById(id).get();
		zBazy.setNazwisko(nazwisko);
		studentRepo.save(zBazy);
	}

	/** Niezakwaterowany student znika z bazy i z listy na ekranie. */
	@Test
	void testUsunieciaNiezakwaterowanegoStudenta() {
		studentRepo.save(student);
		studentBean.wczytaj();
		studentBean.setWybranyStudent(zListy(student.getId()));

		studentBean.deleteStudent();

		Assertions.assertTrue(studentRepo.findById(student.getId()).isEmpty(), "Student powinien zniknąć z bazy");
		Assertions.assertTrue(studentBean.getStudenci().stream().noneMatch(naLiscie -> naLiscie.getId() == student.getId()),
				"Student powinien zniknąć z listy");
		verify(komunikaty).addMessage("Usunięcie", "Usunięto studenta " + KLAPA + " " + SMIESZNY);
	}

	/** Zakwaterowanego studenta nie kasujemy: komunikat zamiast skasowania, student zostaje w pokoju. */
	@Test
	void testUsunieciaZakwaterowanegoStudenta() {
		Pokoj pokoj = new Pokoj();
		pokoj.setNumerPokoju("777");
		pokoj.setLiczbaMiejsc(2);
		pokojRepo.save(pokoj);
		student.setPokoj(pokoj);
		studentRepo.save(student);
		studentBean.wczytaj();
		studentBean.setWybranyStudent(zListy(student.getId()));

		studentBean.deleteStudent();

		Assertions.assertTrue(studentRepo.findById(student.getId()).isPresent(), "Zakwaterowany student nie może zniknąć");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Usunięcie"), contains("zakwaterowan"), isNull());
	}

	/** Student z listy beana, tak jak wybiera go strona (ten sam obiekt, nie kopia z bazy). */
	private Student zListy(long id) {
		return studentBean.getStudenci().stream()
				.filter(naLiscie -> naLiscie.getId() == id)
				.findFirst().orElseThrow();
	}

	/** Za długie imię daje komunikat, a nie stronę błędu: to błąd w danych, który użytkownik poprawi. */
	@Test
	void testDodaniaStudentaZaDlugimImieniem() {
		studentBean.getStudenci();
		long przed = studentRepo.count();
		studentBean.setImie("a".repeat(Student.MAKS_DLUGOSC_IMIENIA_NAZWISKA + 1));
		studentBean.setNazwisko("Kapuściński");
		studentBean.setPlec(Plec.MEZCZYZNA);

		studentBean.onAddNew();

		Assertions.assertEquals(przed, studentRepo.count(), "Student z za długim imieniem nie może trafić do bazy");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Tworzenie"),
				eq("Imię może mieć najwyżej " + Student.MAKS_DLUGOSC_IMIENIA_NAZWISKA + " znaków"), isNull());
	}

	/** To samo przy edycji wiersza: za długie nazwisko nie nadpisuje danych w bazie. */
	@Test
	void testEdycjiStudentaZaDlugimNazwiskiem() {
		studentRepo.save(student);
		student.setNazwisko("a".repeat(Student.MAKS_DLUGOSC_IMIENIA_NAZWISKA + 1));

		studentBean.onRowEdit(new RowEditEvent<Student>(component, behavior, student));

		Assertions.assertEquals(SMIESZNY, studentRepo.findById(student.getId()).get().getNazwisko(),
				"Za długie nazwisko nie może nadpisać studenta w bazie");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Edycja studenta"),
				eq("Nazwisko może mieć najwyżej " + Student.MAKS_DLUGOSC_IMIENIA_NAZWISKA + " znaków"), isNull());
	}

	@Test
	void testGetStudenci() {
		logg.debug("===========> testGetStudenci");
		Assertions.assertEquals(6, studentRepo.findAll().size());
		StudentBean bean = new StudentBean();
		Assertions.assertNotNull(bean);
		bean.setStudentRepo(studentRepo);
		List<Student> stLi = bean.getStudenci();
		Assertions.assertEquals(6, stLi.size());
	}


	/**
	 * Audyt po Etapie 2, punkt A3: to samo dla studentów. Lista w sesji ma się odświeżyć
	 * po {@code wczytaj()}, a nie pokazywać studentów, których w bazie już nie ma.
	 */
	@Test
	void testWczytaniaAktualnychDanych() {
		Assertions.assertEquals(6, studentBean.getStudenci().size());
		studentRepo.deleteAll();
		Student nowy = new Student();
		nowy.setImie("Ola");
		nowy.setNazwisko("Nowa");
		nowy.setPlec(Plec.KOBIETA);
		studentRepo.save(nowy);

		studentBean.wczytaj();

		Assertions.assertEquals(List.of("Nowa"),
				studentBean.getStudenci().stream().map(Student::getNazwisko).toList(),
				"Po wczytaniu lista ma odpowiadać bazie, a nie stanowi sprzed zmiany");
	}

	/**
	 * Błąd wykryty w beanie oznacza żądanie jako nieudane, żeby okienko nowego studenta
	 * zostało otwarte; udany zapis tego nie robi.
	 */
	@Test
	void testOznaczeniaNiepowodzeniaPrzyDodawaniu() {
		studentBean.wczytaj();
		studentBean.setImie("Gerwazy");
		studentBean.setNazwisko("Kapuściński");
		studentBean.setPlec(null);
		studentBean.onAddNew();
		verify(komunikaty, times(1)).oznaczNiepowodzenie();

		studentBean.setPlec(Plec.MEZCZYZNA);
		studentBean.onAddNew();
		verify(komunikaty, times(1)).oznaczNiepowodzenie();
	}

	/** Nowy student staje na liście od razu na swoim miejscu, a nie na końcu. */
	@Test
	void testKolejnosciPoDodaniu() {
		studentBean.wczytaj();
		studentBean.setImie("Gerwazy");
		studentBean.setNazwisko("Bąk");
		studentBean.setPlec(Plec.MEZCZYZNA);

		studentBean.onAddNew();
		List<Long> poDodaniu = studentBean.getStudenci().stream().map(Student::getId).toList();
		studentBean.wczytaj();
		List<Long> wczytani = studentBean.getStudenci().stream().map(Student::getId).toList();

		Assertions.assertEquals(wczytani, poDodaniu, "Lista po dodaniu ma mieć kolejność listy wczytanej na nowo");
	}

	/** Zamknięcie okienka bez zapisu czyści jego pola. */
	@Test
	void testAnulowaniaNowegoStudenta() {
		studentBean.setImie("Gerwazy");
		studentBean.setNazwisko("Kapuściński");
		studentBean.setPlec(Plec.MEZCZYZNA);

		studentBean.anulujNowego();

		Assertions.assertNull(studentBean.getImie(), "Imię");
		Assertions.assertNull(studentBean.getNazwisko(), "Nazwisko");
		Assertions.assertNull(studentBean.getPlec(), "Płeć");
	}
}
