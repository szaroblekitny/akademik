package org.wojtekz.akademik.namedbean;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import jakarta.faces.application.FacesMessage;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.core.Akademik;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;
import org.wojtekz.akademik.util.DaneTestowe;


/**
 * Test beana JSF Zakwateruj.
 * 
 * @author Wojciech Zaręba
 *
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
// metody zmieniające dane wolno wołać tylko kierownikowi
@WithMockUser(roles = "KIEROWNIK")
@WebAppConfiguration
class ZakwaterujBeanTest {
	private static final Logger logg = LogManager.getLogger();
	
	private transient ZakwaterujBean zakwaterujBean;
	private transient DaneTestowe daneTestowe;
	private transient Messagesy komunikaty;
	private static final String ODSWIEZENIE = "/akademik.xhtml?faces-redirect=true";
	private StudentRepository studentRepo;
	private PokojRepository pokojRepo;
	
	@Autowired
	public void setStudentRepo(StudentRepository studentRepo) {
		this.studentRepo = studentRepo;
	}

	@Autowired
	public void setPokojRepo(PokojRepository pokojRepo) {
		this.pokojRepo = pokojRepo;
	}
	
	@Autowired
	public void setZakwaterujBean(ZakwaterujBean zakwaterujBean) {
		logg.debug("-------> setZakwaterujBean {}", zakwaterujBean);
		this.zakwaterujBean = zakwaterujBean;
	}
	
	@Autowired
	public void setDaneTestowe(DaneTestowe daneTestowe) {
		this.daneTestowe = daneTestowe;
	}
	
	
	@BeforeEach
	void setUp() throws Exception {
		logg.debug("-------> setUp ZakwaterujBeanTest");
		
		komunikaty = mock(Messagesy.class);
		zakwaterujBean.setMessagesy(komunikaty);
		Nawigacja nawigacja = mock(Nawigacja.class);
		when(nawigacja.odswiezStrone()).thenReturn(ODSWIEZENIE);
		zakwaterujBean.setNawigacja(nawigacja);
		daneTestowe.wrzucTrocheDanychDoBazy();
		logg.debug("-------> setUp ZakwaterujBeanTest koniec");
	}

	@AfterEach
	void tearDown() throws Exception {
		studentRepo.deleteAll();
		pokojRepo.deleteAll();
	}

	/**
	 * Test funkcji kwaterowania. Pobiera pierwszego studenta z danych testowych,
	 * sprawdza, czy ma on uzupełnione pole pokój i sprawdza,
	 * czy jest to właściwy pokój.
	 * 
	 */
	@Test
	void testZakwateruj() {
		logg.debug("=============>>> testZakwateruj");
		Assertions.assertNotNull(zakwaterujBean);
		Optional<Student> studenPrzed = studentRepo.findById(daneTestowe.getStudent1().getId());

		Assertions.assertFalse(studenPrzed.isEmpty(), "----> Nie ma studenta");
		
		Student testStudent = studenPrzed.get();
		
		Assertions.assertNull(testStudent.getPokoj());
		
		zakwaterujBean.zakwateruj();
		testStudent = studentRepo.findById(daneTestowe.getStudent1().getId()).get();
		
		Assertions.assertNotNull(testStudent.getPokoj());
		Assertions.assertEquals(daneTestowe.getPokoj2().getId(), testStudent.getPokoj().getId());
	}


	/** Wszyscy mają pokój (dane testowe: 9 miejsc na 6 osób): komunikat informacyjny. */
	@Test
	void testKomunikatuUdanegoKwaterowania() {
		zakwaterujBean.zakwateruj();

		Mockito.verify(komunikaty).addMessage(Mockito.eq(FacesMessage.SEVERITY_INFO), Mockito.eq("Kwaterowanie"),
				Mockito.eq("Kwaterowanie udane"), Mockito.isNull());
	}

	/**
	 * Ktoś został bez pokoju (czterech dodatkowych mężczyzn: 10 osób na 9 miejsc): komunikat
	 * jest błędem, żeby użytkownik go nie przeoczył.
	 */
	@Test
	void testKomunikatuNieudanegoKwaterowania() {
		for (int numer = 101; numer <= 104; numer++) {
			studentRepo.save(student("Dodatkowy", "Student" + numer));
		}

		zakwaterujBean.zakwateruj();

		Mockito.verify(komunikaty).addMessage(Mockito.eq(FacesMessage.SEVERITY_ERROR), Mockito.eq("Kwaterowanie"),
				Mockito.startsWith("Bez miejsca zostało osób: 1"), Mockito.isNull());
	}

	/** Po kwaterowaniu strona wczytuje się od nowa, żeby tabele pokazały przydziały. */
	@Test
	void testOdswiezeniaPoKwaterowaniu() {
		Assertions.assertEquals(ODSWIEZENIE, zakwaterujBean.zakwateruj());
	}

	/** Po opróżnieniu strona wczytuje się od nowa, żeby tabele pokazały pusty akademik. */
	@Test
	void testOdswiezeniaPoOproznieniu() {
		Assertions.assertEquals(ODSWIEZENIE, zakwaterujBean.oproznij());
	}

	/**
	 * Ktoś zmienił dane w trakcie kwaterowania: komunikat, że nic się nie zapisało, i odświeżenie
	 * strony, a nie strona błędu.
	 */
	@Test
	void testKonfliktuPrzyKwaterowaniu() {
		Akademik akademik = mock(Akademik.class);
		when(akademik.zakwaterujOdNowa()).thenThrow(new OptimisticLockingFailureException("konflikt testowy"));
		zakwaterujBean.setAkademik(akademik);

		String przejscie = Assertions.assertDoesNotThrow(() -> zakwaterujBean.zakwateruj());

		Assertions.assertEquals(ODSWIEZENIE, przejscie);
		Mockito.verify(komunikaty).addMessage(FacesMessage.SEVERITY_ERROR, "Kwaterowanie",
				"Ktoś w międzyczasie zmienił dane. Kwaterunek nie został zapisany, spróbuj ponownie.", null);
	}

	/** To samo przy opróżnianiu. */
	@Test
	void testKonfliktuPrzyOproznianiu() {
		Akademik akademik = mock(Akademik.class);
		doThrow(new OptimisticLockingFailureException("konflikt testowy")).when(akademik).oproznij();
		zakwaterujBean.setAkademik(akademik);

		String przejscie = Assertions.assertDoesNotThrow(() -> zakwaterujBean.oproznij());

		Assertions.assertEquals(ODSWIEZENIE, przejscie);
		Mockito.verify(komunikaty).addMessage(FacesMessage.SEVERITY_ERROR, "Opróżnianie",
				"Ktoś w międzyczasie zmienił dane. Akademik nie został opróżniony, spróbuj ponownie.", null);
	}

	/**
	 * Ktoś trzyma blokadę i baza przerwała czekanie (tak samo zgłasza zakleszczenie). Dane się
	 * jeszcze nie zmieniły, więc komunikat jest inny niż przy konflikcie.
	 */
	@Test
	void testKwaterowaniaPrzyCudzejBlokadzie() {
		Akademik akademik = mock(Akademik.class);
		when(akademik.zakwaterujOdNowa()).thenThrow(new CannotAcquireLockException("blokada testowa"));
		zakwaterujBean.setAkademik(akademik);

		String przejscie = Assertions.assertDoesNotThrow(() -> zakwaterujBean.zakwateruj());

		Assertions.assertEquals(ODSWIEZENIE, przejscie);
		Mockito.verify(komunikaty).addMessage(FacesMessage.SEVERITY_ERROR, "Kwaterowanie",
				"Kwaterunek nie został zapisany. Ktoś właśnie zmienia te dane. Spróbuj ponownie za chwilę.", null);
	}

	/** To samo przy opróżnianiu. */
	@Test
	void testOproznianiaPrzyCudzejBlokadzie() {
		Akademik akademik = mock(Akademik.class);
		doThrow(new CannotAcquireLockException("blokada testowa")).when(akademik).oproznij();
		zakwaterujBean.setAkademik(akademik);

		String przejscie = Assertions.assertDoesNotThrow(() -> zakwaterujBean.oproznij());

		Assertions.assertEquals(ODSWIEZENIE, przejscie);
		Mockito.verify(komunikaty).addMessage(FacesMessage.SEVERITY_ERROR, "Opróżnianie",
				"Akademik nie został opróżniony. Ktoś właśnie zmienia te dane. Spróbuj ponownie za chwilę.", null);
	}

	private static Student student(String imie, String nazwisko) {
		Student student = new Student();
		student.setImie(imie);
		student.setNazwisko(nazwisko);
		student.setPlec(Plec.MEZCZYZNA);
		return student;
	}
}
