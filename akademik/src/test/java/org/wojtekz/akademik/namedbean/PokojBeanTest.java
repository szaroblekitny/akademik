package org.wojtekz.akademik.namedbean;

import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.UIComponentBase;
import jakarta.faces.component.behavior.Behavior;
import jakarta.faces.component.behavior.BehaviorBase;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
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
import org.wojtekz.akademik.service.PokojService;
import org.wojtekz.akademik.service.ZajetyNumerException;

/**
 * Test beana JSF dla pokoi. Generalnie chodzi o to, że Sonar
 * bardzo sugeruje testować też takie klasy.
 * 
 * @author Wojciech Zaręba
 *
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
// metody zmieniające dane wolno wołać tylko kierownikowi
@WithMockUser(roles = "KIEROWNIK")
@WebAppConfiguration
class PokojBeanTest {
	private static final Logger logg = LogManager.getLogger();
	
	private transient Pokoj pokoik100;
	private transient Pokoj pokoik200;
	private transient Pokoj pokoik500;
	private transient Student student;
	private transient ArrayList<Student> studenty = new ArrayList<>();
	
	
	private transient PokojBean testowanyBean;
	private transient PokojRepository pokojRepository;
	private transient StudentRepository studentRepo;
	private transient Messagesy komunikaty = mock(Messagesy.class);
	private transient Nawigacja nawigacja = mock(Nawigacja.class);
	private transient static UIComponent component;
	private transient static Behavior behavior;
	

	@Autowired
	public void setStudentRepo(StudentRepository studentRepo) {
		this.studentRepo = studentRepo;
	}
	
	@Autowired
	public void setPokojRepository(PokojRepository pokojRepository) {
		this.pokojRepository = pokojRepository;
	}
	
	@Autowired
	public void setTestowanyBean(PokojBean testowanyBean) {
		this.testowanyBean = testowanyBean;
	}

	@BeforeAll
	static void setup() {
		class TestComponent extends UIComponentBase {
			@Override
			public String getFamily() {
				return "test";
			}
		};

		component = new TestComponent();
		behavior = new BehaviorBase();
	}

	@BeforeEach
	void init() throws Exception {
		logg.debug("---------+> setUp PokojBeanTest");
		studentRepo.deleteAll();
		// sprawdzenie, czy nie zostały pokoje z poprzedniego testu
		// i ewentualne kasowanie
		long ile = pokojRepository.count();
		if (ile > 0L) {
			List<Pokoj> pokoje = pokojRepository.findAll();
			logg.trace("Mamy pokoje ------+> {}", Arrays.toString(pokoje.toArray()));
			pokojRepository.deleteAll();
		}

		testowanyBean.setMessagesy(komunikaty);
		testowanyBean.setNawigacja(nawigacja);
		
		pokoik100 = new Pokoj();
		pokoik100.setNumerPokoju("100");
		pokoik100.setLiczbaMiejsc(10);
		pokoik100.setZakwaterowani(new ArrayList<Student>());
		pokojRepository.save(pokoik100);
		
		pokoik200 = new Pokoj();
		pokoik200.setNumerPokoju("200");
		pokoik200.setLiczbaMiejsc(15);
		pokoik200.setZakwaterowani(new ArrayList<Student>());
		pokojRepository.save(pokoik200);
		
		student = new Student();
		student.setImie("Jan");
		student.setNazwisko("Nowakowaski");
		student.setPlec(Plec.MEZCZYZNA);
		studentRepo.save(student);
		
		studenty.add(student);
		
		pokoik500 = new Pokoj();
		pokoik500.setNumerPokoju("500");
		pokoik500.setLiczbaMiejsc(20);
		pokoik500.setZakwaterowani(studenty);
		pokojRepository.save(pokoik500);

	}

	// --------------------------------------------
	
	@Test
	void testGetPokoje() {
		logg.debug("===========> testGetPokoje");
		Assertions.assertNotNull(testowanyBean, "PokBean nullem getPok");
		List<Pokoj> lista = testowanyBean.getPokoje();
		Assertions.assertEquals(3, lista.size());
		Assertions.assertEquals("200", lista.get(1).getNumerPokoju());
	}
	
	@Test
	void testPobierzPokoje() {
		logg.debug("===========> testPobierzPokoje");
		Assertions.assertEquals(3, pokojRepository.count());
		Assertions.assertNotNull(testowanyBean, "PokBean nullem pobPok");
		List<String> pokStrList = testowanyBean.pobierzPokoje();
		Assertions.assertEquals(3, pokStrList.size());
		Assertions.assertEquals("Pokoj [id=" + pokoik500.getId() + ", numerPokoju=500, liczbaMiejsc=20]", pokStrList.get(2));
	}
	
	@Test
	void testOnRowEdit() {
		logg.debug("===========> testOnRowEdit");
		Assertions.assertNotNull(testowanyBean, "PokBean nullem (edit)");
		Assertions.assertNotNull(pokoik500);
		Assertions.assertNotNull(component, "Komponent nullem");
		Assertions.assertNotNull(behavior, "Zachowanie nullem");
		logg.debug("-------> wywołanie OnRowEdit");
		testowanyBean.onRowEdit(new RowEditEvent<Pokoj>(component, behavior, pokoik500));
		verify(komunikaty).addMessage("Edycja", "Zapisany Pokoj [id=" + pokoik500.getId() + ", numerPokoju=500, liczbaMiejsc=20]");
		Assertions.assertEquals("500", pokoik500.getNumerPokoju());
	}
	
	@Test
	void testOnRowCancel() {
		logg.debug("===========> testOnRowCancel");
		Assertions.assertNotNull(pokoik500, "Pokój nullem (canc.)");
		Assertions.assertNotNull(testowanyBean, "PokBean nullem (cancel)");
		testowanyBean.onRowCancel(new RowEditEvent<Pokoj>(component, behavior, pokoik500));
		verify(komunikaty).addMessage("Edycja anulowana", String.valueOf(pokoik500.getId()));
	}

	@Test
	void testOnAddNew() {
		logg.debug("===========> testOnAddNew");
		Assertions.assertNotNull(testowanyBean, "PokBean nullem (add new)");
		testowanyBean.getPokoje();
		testowanyBean.setNumerPokoju("102");
		testowanyBean.setLiczbaMiejsc(20);
		testowanyBean.onAddNew();
		Assertions.assertEquals(4, pokojRepository.count());
	}
	
	// --- punkt B2 audytu po Etapie 2: walidacja, pierwszy pokój, kasowanie ---

	/** Pokój dodany do pustej bazy dostaje ID z sekwencji, także na liście beana. */
	@Test
	void testDodaniaPierwszegoPokojuDoPustejBazy() {
		studentRepo.deleteAll();
		pokojRepository.deleteAll();
		testowanyBean.wczytaj();
		testowanyBean.setNumerPokoju("101");
		testowanyBean.setLiczbaMiejsc(2);

		testowanyBean.onAddNew();

		Assertions.assertEquals(1, pokojRepository.count(), "Pokój powinien trafić do bazy");
		Assertions.assertTrue(pokojRepository.findByNumerPokoju("101").get(0).getId() > 0,
				"Pokój w bazie powinien mieć ID z sekwencji");
		Assertions.assertTrue(zListy("101").getId() > 0, "Pokój na liście beana powinien mieć ID z bazy");
	}

	@Test
	void testDodaniaPokojuZaDlugiegoNumeru() {
		testowanyBean.wczytaj();
		testowanyBean.setNumerPokoju("123456");
		testowanyBean.setLiczbaMiejsc(2);

		testowanyBean.onAddNew();

		Assertions.assertEquals(3, pokojRepository.count(), "Pokój z numerem dłuższym niż 5 znaków nie może trafić do bazy");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Tworzenie"), contains("5 znaków"), isNull());
	}

	@Test
	void testDodaniaPokojuBezMiejsc() {
		testowanyBean.wczytaj();
		testowanyBean.setNumerPokoju("102");
		testowanyBean.setLiczbaMiejsc(0);

		testowanyBean.onAddNew();

		Assertions.assertEquals(3, pokojRepository.count(), "Pokój z 0 miejsc nie może trafić do bazy");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Tworzenie"), contains("miejsc"), isNull());
	}

	/** Bez podanej liczby miejsc pokój też nie trafia do bazy, a bean nie rzuca wyjątku. */
	@Test
	void testDodaniaPokojuBezPodanejLiczbyMiejsc() {
		testowanyBean.wczytaj();
		testowanyBean.setNumerPokoju("300");
		testowanyBean.setLiczbaMiejsc(null);

		testowanyBean.onAddNew();

		Assertions.assertEquals(3, pokojRepository.count(), "Pokój bez liczby miejsc nie może trafić do bazy");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Tworzenie"), contains("miejsc"), isNull());
	}

	/** Więcej miejsc, niż przyjmuje schemat pliku danych, zepsułoby potem eksport. */
	@Test
	void testDodaniaPokojuZaWieluMiejsc() {
		testowanyBean.wczytaj();
		testowanyBean.setNumerPokoju("102");
		testowanyBean.setLiczbaMiejsc(Pokoj.MAKS_LICZBA_MIEJSC + 1);

		testowanyBean.onAddNew();

		Assertions.assertEquals(3, pokojRepository.count(), "Pokój z 21 miejscami nie może trafić do bazy");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Tworzenie"),
				eq("Liczba miejsc musi wynosić od 1 do 20"), isNull());
	}

	@Test
	void testDodaniaPokojuZPowtorzonymNumerem() {
		testowanyBean.wczytaj();
		testowanyBean.setNumerPokoju("200");
		testowanyBean.setLiczbaMiejsc(2);

		testowanyBean.onAddNew();

		Assertions.assertEquals(3, pokojRepository.count(), "Drugi pokój o tym samym numerze nie może trafić do bazy");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Tworzenie"), contains("już"), isNull());
	}

	@Test
	void testEdycjiPokojuZaDlugiegoNumeru() {
		pokoik200.setNumerPokoju("123456");

		testowanyBean.onRowEdit(new RowEditEvent<Pokoj>(component, behavior, pokoik200));

		Assertions.assertEquals("200", pokojRepository.findById(pokoik200.getId()).get().getNumerPokoju(),
				"Za długi numer nie może nadpisać pokoju w bazie");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Edycja"), contains("5 znaków"), isNull());
	}

	@Test
	void testEdycjiPokojuZaWieluMiejsc() {
		pokoik100.setLiczbaMiejsc(Pokoj.MAKS_LICZBA_MIEJSC + 1);

		testowanyBean.onRowEdit(new RowEditEvent<Pokoj>(component, behavior, pokoik100));

		Assertions.assertEquals(10, pokojRepository.findById(pokoik100.getId()).get().getLiczbaMiejsc(),
				"Za duża liczba miejsc nie może nadpisać pokoju w bazie");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Edycja"),
				eq("Liczba miejsc musi wynosić od 1 do 20"), isNull());
	}

	/**
	 * Zajętego pokoju nie da się edytować (dopisane do punktu B2 15.11.2026): zmniejszenie
	 * liczby miejsc mogłoby zostawić więcej mieszkańców niż miejsc. Dawniej edycja
	 * po cichu wykwaterowywała wszystkich mieszkańców.
	 */
	@Test
	void testEdycjiZajetegoPokoju() {
		student.setPokoj(pokoik500);
		studentRepo.save(student);
		Pokoj edytowany = pokojRepository.findById(pokoik500.getId()).get();
		edytowany.setLiczbaMiejsc(1);

		testowanyBean.onRowEdit(new RowEditEvent<Pokoj>(component, behavior, edytowany));

		Assertions.assertEquals(20, pokojRepository.findById(pokoik500.getId()).get().getLiczbaMiejsc(),
				"Zmiana zajętego pokoju nie może trafić do bazy");
		Assertions.assertNotNull(studentRepo.findById(student.getId()).get().getPokoj(),
				"Mieszkaniec ma zostać w pokoju");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Edycja"), contains("mieszka"), isNull());
	}

	/** Ktoś zmienił pokój po wczytaniu listy: komunikat, a lista pokazuje to, co jest w bazie. */
	@Test
	void testEdycjiNieaktualnegoPokoju() {
		testowanyBean.wczytaj();
		Pokoj edytowany = zListy("100");
		zmienMiejsca(edytowany.getId(), 5);
		edytowany.setLiczbaMiejsc(7);

		testowanyBean.onRowEdit(new RowEditEvent<Pokoj>(component, behavior, edytowany));

		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Edycja"), contains("Ktoś w międzyczasie"), isNull());
		verify(nawigacja).odswiezStroneOdRazu();
		Assertions.assertEquals(5, pokojRepository.findById(edytowany.getId()).get().getLiczbaMiejsc());
		Assertions.assertEquals(5, zListy("100").getLiczbaMiejsc());
	}

	/** Tak samo przy kasowaniu: pokój zostaje, a użytkownik widzi jego nowe dane. */
	@Test
	void testUsunieciaNieaktualnegoPokoju() {
		testowanyBean.wczytaj();
		Pokoj usuwany = zListy("100");
		zmienMiejsca(usuwany.getId(), 5);
		testowanyBean.setWybranyPokoj(usuwany);

		testowanyBean.deletePokoj();

		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Usunięcie"), contains("Ktoś w międzyczasie"), isNull());
		Assertions.assertTrue(pokojRepository.findById(usuwany.getId()).isPresent(), "Zmieniony pokój nie może zniknąć");
		Assertions.assertEquals(5, zListy("100").getLiczbaMiejsc());
	}

	/**
	 * Ktoś trzyma blokadę na pokoju i baza przerwała czekanie: komunikat i odświeżenie strony,
	 * a nie strona błędu. Dane się jeszcze nie zmieniły, więc komunikat jest inny niż przy konflikcie.
	 */
	@Test
	void testEdycjiPrzyCudzejBlokadzie() {
		PokojService zablokowana = mock(PokojService.class);
		when(zablokowana.zmien(any())).thenThrow(new CannotAcquireLockException("blokada testowa"));
		testowanyBean.setPokojService(zablokowana);

		Assertions.assertDoesNotThrow(
				() -> testowanyBean.onRowEdit(new RowEditEvent<Pokoj>(component, behavior, new Pokoj())));

		verify(komunikaty).addMessage(FacesMessage.SEVERITY_ERROR, "Edycja",
				"Ktoś właśnie zmienia te dane. Spróbuj ponownie za chwilę.", null);
		verify(nawigacja).odswiezStroneOdRazu();
	}

	/** Tak samo przy kasowaniu. */
	@Test
	void testUsunieciaPrzyCudzejBlokadzie() {
		PokojService zablokowana = mock(PokojService.class);
		when(zablokowana.usun(any())).thenThrow(new CannotAcquireLockException("blokada testowa"));
		testowanyBean.setPokojService(zablokowana);
		testowanyBean.setWybranyPokoj(new Pokoj());

		Assertions.assertDoesNotThrow(() -> testowanyBean.deletePokoj());

		verify(komunikaty).addMessage(FacesMessage.SEVERITY_ERROR, "Usunięcie",
				"Ktoś właśnie zmienia te dane. Spróbuj ponownie za chwilę.", null);
		verify(nawigacja).odswiezStroneOdRazu();
	}

	/**
	 * Ktoś zajął numer w trakcie dodawania: zwykły komunikat, a okienko zostaje otwarte
	 * z wpisanymi danymi, więc wystarczy zmienić numer.
	 */
	@Test
	void testDodaniaNumeruZajetegoWTrakcie() {
		PokojService zajeta = mock(PokojService.class);
		when(zajeta.dodaj("105", 2)).thenThrow(new ZajetyNumerException("Pokój o numerze 105 już jest", null));
		testowanyBean.setPokojService(zajeta);
		testowanyBean.setNumerPokoju("105");
		testowanyBean.setLiczbaMiejsc(2);

		Assertions.assertDoesNotThrow(() -> testowanyBean.onAddNew());

		verify(komunikaty).addMessage(FacesMessage.SEVERITY_ERROR, "Tworzenie", "Pokój o numerze 105 już jest", null);
		verify(komunikaty).oznaczNiepowodzenie();
		Assertions.assertEquals("105", testowanyBean.getNumerPokoju());
	}

	/** Ktoś dodaje ten sam numer w długiej transakcji, np. w imporcie, i baza przerwała czekanie na nią. */
	@Test
	void testDodaniaPrzyCudzejBlokadzie() {
		PokojService zablokowana = mock(PokojService.class);
		when(zablokowana.dodaj("105", 2)).thenThrow(new CannotAcquireLockException("blokada testowa"));
		testowanyBean.setPokojService(zablokowana);
		testowanyBean.setNumerPokoju("105");
		testowanyBean.setLiczbaMiejsc(2);

		Assertions.assertDoesNotThrow(() -> testowanyBean.onAddNew());

		verify(komunikaty).addMessage(FacesMessage.SEVERITY_ERROR, "Tworzenie",
				"Ktoś właśnie zmienia te dane. Spróbuj ponownie za chwilę.", null);
		verify(komunikaty).oznaczNiepowodzenie();
	}

	/** Zajęty w trakcie edycji numer: komunikat i odświeżenie strony, jak przy innych błędach edycji. */
	@Test
	void testEdycjiNaNumerZajetyWTrakcie() {
		PokojService zajeta = mock(PokojService.class);
		when(zajeta.zmien(any())).thenThrow(new ZajetyNumerException("Pokój o numerze 105 już jest", null));
		testowanyBean.setPokojService(zajeta);

		Assertions.assertDoesNotThrow(
				() -> testowanyBean.onRowEdit(new RowEditEvent<Pokoj>(component, behavior, new Pokoj())));

		verify(komunikaty).addMessage(FacesMessage.SEVERITY_ERROR, "Edycja", "Pokój o numerze 105 już jest", null);
		verify(nawigacja).odswiezStroneOdRazu();
	}

	/**
	 * Dwie edycje tego samego wiersza bez odświeżenia strony: własna wcześniejsza zmiana
	 * to nie konflikt. Pokój na liście ma też wczytanych mieszkańców, bo strona sprawdza
	 * po zamknięciu transakcji, czy jest pusty.
	 */
	@Test
	void testDwochEdycjiPodRzad() {
		testowanyBean.wczytaj();
		for (int miejsca : List.of(5, 6)) {
			Pokoj edytowany = zListy("100");
			edytowany.setLiczbaMiejsc(miejsca);
			testowanyBean.onRowEdit(new RowEditEvent<Pokoj>(component, behavior, edytowany));
		}

		verify(komunikaty, never()).addMessage(eq(FacesMessage.SEVERITY_ERROR), any(), any(), any());
		Assertions.assertEquals(6, pokojRepository.findById(pokoik100.getId()).get().getLiczbaMiejsc());
		Assertions.assertTrue(zListy("100").getZakwaterowani().isEmpty());
	}

	/** Zmiana zrobiona przez kogoś innego: rekord wczytany z bazy, zmieniony i zapisany osobno. */
	private void zmienMiejsca(long id, int liczbaMiejsc) {
		Pokoj zBazy = pokojRepository.findById(id).get();
		zBazy.setLiczbaMiejsc(liczbaMiejsc);
		pokojRepository.save(zBazy);
	}

	/** Pokój z mieszkańcami: komunikat zamiast błędu klucza obcego, pokój zostaje. */
	@Test
	void testUsunieciaPokojuZMieszkancami() {
		student.setPokoj(pokoik500);
		studentRepo.save(student);
		testowanyBean.wczytaj();
		testowanyBean.setWybranyPokoj(zListy("500"));

		testowanyBean.deletePokoj();

		Assertions.assertTrue(pokojRepository.findById(pokoik500.getId()).isPresent(), "Pokój z mieszkańcami nie może zniknąć");
		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq("Usunięcie"), contains("mieszka"), isNull());
	}

	/** Pokój z listy beana, tak jak wybiera go strona (ten sam obiekt, nie kopia z bazy). */
	private Pokoj zListy(String numer) {
		return testowanyBean.getPokoje().stream()
				.filter(pokoj -> numer.equals(pokoj.getNumerPokoju()))
				.findFirst().orElseThrow();
	}

	/** Pusty pokój znika z bazy i z listy na ekranie. */
	@Test
	void testUsunieciaPustegoPokoju() {
		testowanyBean.wczytaj();
		testowanyBean.setWybranyPokoj(zListy("100"));

		testowanyBean.deletePokoj();

		Assertions.assertTrue(pokojRepository.findById(pokoik100.getId()).isEmpty(), "Pusty pokój powinien zniknąć z bazy");
		Assertions.assertEquals(2, testowanyBean.getPokoje().size(), "Pusty pokój powinien zniknąć z listy");
		verify(komunikaty).addMessage("Usunięcie", "Usunięto pokój 100");
	}


	// --------------------------------------------

	@AfterEach
	void tearDown() throws Exception {
		logg.debug("---------+> tearDown PokojBeanTest");
		studentRepo.deleteAll();
		pokojRepository.deleteAll();
	}


	/**
	 * Audyt po Etapie 2, punkt A3: lista w sesji była wczytywana tylko raz, więc po imporcie
	 * (tu udawanym przez zmianę bazy wprost) ekran pokazywał stare pokoje. Po {@code wczytaj()}
	 * bean ma pokazywać to, co jest w bazie.
	 */
	@Test
	void testWczytaniaAktualnychDanych() {
		Assertions.assertEquals(3, testowanyBean.getPokoje().size());
		studentRepo.deleteAll();
		pokojRepository.deleteAll();
		Pokoj nowy = new Pokoj();
		nowy.setNumerPokoju("999");
		nowy.setLiczbaMiejsc(2);
		pokojRepository.save(nowy);

		testowanyBean.wczytaj();

		Assertions.assertEquals(List.of("999"),
				testowanyBean.getPokoje().stream().map(Pokoj::getNumerPokoju).toList(),
				"Po wczytaniu lista ma odpowiadać bazie, a nie stanowi sprzed zmiany");
	}

	/**
	 * Pokoje na stronie są uporządkowane według numeru, a nie w kolejności zapisu w bazie:
	 * pokój 150 zapisany po 500 ma stanąć między 100 a 200.
	 */
	@Test
	void testKolejnosciPokoi() {
		Pokoj pokoik150 = new Pokoj();
		pokoik150.setNumerPokoju("150");
		pokoik150.setLiczbaMiejsc(2);
		pokojRepository.save(pokoik150);

		testowanyBean.wczytaj();

		Assertions.assertEquals(List.of("100", "150", "200", "500"),
				testowanyBean.getPokoje().stream().map(Pokoj::getNumerPokoju).toList(),
				"Pokoje mają być uporządkowane według numeru");
	}

	/**
	 * Błąd wykryty w beanie oznacza żądanie jako nieudane, żeby okienko nowego pokoju
	 * zostało otwarte; udany zapis tego nie robi.
	 */
	@Test
	void testOznaczeniaNiepowodzeniaPrzyDodawaniu() {
		testowanyBean.wczytaj();
		testowanyBean.setNumerPokoju("200");
		testowanyBean.setLiczbaMiejsc(2);
		testowanyBean.onAddNew();
		verify(komunikaty, times(1)).oznaczNiepowodzenie();

		testowanyBean.setNumerPokoju("300");
		testowanyBean.setLiczbaMiejsc(2);
		testowanyBean.onAddNew();
		verify(komunikaty, times(1)).oznaczNiepowodzenie();
	}

	/** Nowy pokój staje na liście od razu na swoim miejscu, a nie na końcu. */
	@Test
	void testKolejnosciPoDodaniu() {
		testowanyBean.wczytaj();
		testowanyBean.setNumerPokoju("150");
		testowanyBean.setLiczbaMiejsc(2);

		testowanyBean.onAddNew();

		Assertions.assertEquals(List.of("100", "150", "200", "500"),
				testowanyBean.getPokoje().stream().map(Pokoj::getNumerPokoju).toList(),
				"Nowy pokój ma stanąć według numeru");
	}

	/** Zamknięcie okienka bez zapisu czyści jego pola. */
	@Test
	void testAnulowaniaNowegoPokoju() {
		testowanyBean.setNumerPokoju("300");
		testowanyBean.setLiczbaMiejsc(2);

		testowanyBean.anulujNowy();

		Assertions.assertNull(testowanyBean.getNumerPokoju(), "Numer pokoju");
		Assertions.assertNull(testowanyBean.getLiczbaMiejsc(), "Liczba miejsc");
	}
}
