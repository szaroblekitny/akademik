package org.wojtekz.akademik.namedbean;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import jakarta.faces.application.FacesMessage;


import org.apache.logging.log4j.Logger;
import org.primefaces.event.RowEditEvent;
import org.apache.logging.log4j.LogManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import org.wojtekz.akademik.conf.ZakresWidoku;
import org.wojtekz.akademik.core.PolskaKolejnosc;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.repo.StudentRepository;
import org.wojtekz.akademik.service.StudentService;
import org.wojtekz.akademik.service.WynikZapisu;

/**
 * Obsługa studentów od strony aplikacji JSF.
 * <p>
 * Dodawanie, zmianę i usuwanie studentów wraz z regułami robi {@link StudentService}; bean
 * czyta pola okienka, wyświetla komunikaty i odświeża listę na ekranie.
 * <p>
 * Każda karta przeglądarki ma własny egzemplarz ({@link ZakresWidoku}), więc lista i wybrany
 * student są zawsze te, które widać w tej karcie.
 * 
 * @author Wojciech Zaręba
 *
 */
@Component
@Scope(ZakresWidoku.WIDOK)
public class StudentBean implements Serializable {
	private static final long serialVersionUID = 297092190215801549L;
	private static final Logger logg = LogManager.getLogger();

	private transient List<Student> studenci;
	private transient Student wybranyStudent;
	
	// dane dodane w celu dodania studenta do listy
	private transient String imie;
	private transient String nazwisko;
	private transient Plec plec;
	
	private transient Messagesy komunikaty;
	private transient StudentRepository studentRepository;
	private transient StudentService studentService;
	
	@Autowired
	public void setMessagesy(Messagesy komunikaty) {
		this.komunikaty = komunikaty;
	}
	
	@Autowired
	public void setStudentService(StudentService studentService) {
		this.studentService = studentService;
	}

	@Autowired
	public void setStudentRepo(StudentRepository studentRepo) {
		this.studentRepository = studentRepo;
	}
	

	public Student getWybranyStudent() {
		return wybranyStudent;
	}

	public void setWybranyStudent(Student wybranyStudent) {
		this.wybranyStudent = wybranyStudent;
	}

	public String getImie() {
		return imie;
	}

	public void setImie(String imie) {
		this.imie = imie;
	}

	public String getNazwisko() {
		return nazwisko;
	}

	public void setNazwisko(String nazwisko) {
		this.nazwisko = nazwisko;
	}
	
	public Plec getPlec() {
		return plec;
	}

	public void setPlec(Plec plec) {
		this.plec = plec;
	}

	/**
	 * Lista studentów dla tabeli na stronie głównej. Brana z bazy <b>tylko</b>
	 * w przypadku, gdy jest nullem; kolejność opisuje {@link #wczytaj()}.
	 * 
	 * @return wszyscy studenci w kolejności do wyświetlenia
	 */
	public List<Student> getStudenci() {
		logg.trace("---------> początek getStudenci");
		if (studenci == null) {
			wczytaj();
		}
		return studenci;
	}
		
	/**
	 * Reakcja na zdarzenie edycji rekordu: zapis przez {@link StudentService#zmien(Student)}
	 * i komunikat z wynikiem. Zakwaterowanego studenta usługa nie zmienia; strona pokazuje
	 * wtedy wyszarzony ołówek, ale usługa sprawdza stan w bazie sama.
	 * 
	 * @param event zdarzenie edycji z komponentu p:cellEditor
	 */
	public void onRowEdit(RowEditEvent<Student> event) {
		WynikZapisu<Student> wynik = studentService.zmien(event.getObject());
		if (!wynik.udany()) {
			wynik.bledy().forEach(blad -> komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Edycja studenta", blad, null));
			// obiekt w liście ma już błędny wpis z formularza; przy następnym
			// wyświetleniu lista wczyta się na nowo z bazy, gdzie dane są nietknięte
			studenci = null;
			return;
		}
		komunikaty.addMessage("Edycja studenta", "Zapisany " + wynik.obiekt().toString());
	}
	
	/**
	 * Reakcja na zdarzenie anulowania edycji. Tylko wyświetla komunikat.
	 * 
	 * @param event zdarzenie anulowania edycji z komponentu p:cellEditor
	 */
	public void onRowCancel(RowEditEvent<?> event) {
		komunikaty.addMessage("Edycja anulowana", String.valueOf(((Student) event.getObject()).getId()));
	}

	/**
	 * Nowy rekord. Metoda wywoływana w okienku nowego studenta: zapis przez
	 * {@link StudentService#dodaj(String, String, Plec)}. Po zapisie lista wczytuje się
	 * na nowo, więc nowy student stoi od razu na swoim miejscu w kolejności.
	 * <p>
	 * Przy błędzie w danych żądanie jest oznaczone jako nieudane, więc okienko zostaje
	 * otwarte i pokazuje komunikaty.
	 */
	public void onAddNew() {
		logg.debug("--------> dodanie nowego studenta");
		WynikZapisu<Student> wynik = studentService.dodaj(this.imie, this.nazwisko, this.plec);
		if (!wynik.udany()) {
			wynik.bledy().forEach(blad -> komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Tworzenie", blad, null));
			komunikaty.oznaczNiepowodzenie();
			return;
		}
		wczytaj();
		komunikaty.addMessage("Tworzenie", "Nowy student " + wynik.obiekt().toString());
		anulujNowego();
	}
	

	/**
	 * Czyści pola okienka nowego studenta, gdy użytkownik je zamyka bez zapisu.
	 */
	public void anulujNowego() {
		this.imie = null;
		this.nazwisko = null;
		this.plec = null;
	}

	/**
	 * Usuwa wybranego studenta przez {@link StudentService#usun(Student)}, z bazy i z listy
	 * na ekranie. Pytanie o potwierdzenie zadaje strona, a metoda wyświetla komunikat
	 * z wynikiem. Zakwaterowanego studenta usługa nie kasuje; strona pokazuje wtedy
	 * wyszarzony kosz. Komunikaty i tabelę odświeża atrybut {@code update} przycisku na stronie.
	 */
	public void deleteStudent() {
		logg.debug("-----> usunięcie studenta {}", wybranyStudent.getId());
		WynikZapisu<Student> wynik = studentService.usun(wybranyStudent);
		if (!wynik.udany()) {
			wynik.bledy().forEach(blad -> komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Usunięcie", blad, null));
			return;
		}
		komunikaty.addMessage("Usunięcie", "Usunięto studenta " + wybranyStudent.getImie() + " " + wybranyStudent.getNazwisko());
		studenci.remove(wybranyStudent);
		wybranyStudent = null;
	}

	/**
	 * Wczytuje studentów z bazy na nowo. Strona woła tę metodę
	 * przez {@code <f:viewAction>} przy każdym wejściu na nią, więc po imporcie, kwaterowaniu
	 * czy zmianach na innym ekranie lista nie jest już nieaktualna. Między kliknięciami
	 * na tej samej stronie (AJAX) lista zostaje w widoku, bo przyciski w wierszach tabeli
	 * wskazują rekordy numerem wiersza na tej liście.
	 * <p>
	 * Studenci są uporządkowani według nazwisk i imion, bez względu na pokój, więc
	 * kwaterowanie nie zmienia kolejności wierszy (pokoje z mieszkańcami pokazuje raport).
	 * Sortuje Java, a nie baza ({@code ORDER BY}):
	 * {@link PolskaKolejnosc} (polski {@code Collator}) daje tę samą kolejność liter
	 * w testach (HSQLDB), w Tomcacie (PostgreSQL) i w raporcie kwaterunku, niezależnie
	 * od ustawień bazy.
	 */
	public void wczytaj() {
		logg.debug("---------> wczytanie studentów z bazy");
		// nowy komparator przy każdym wywołaniu, bo Collator nie jest bezpieczny wielowątkowo
		Comparator<String> napisy = PolskaKolejnosc.napisow();
		Comparator<Student> kolejnosc = Comparator
				.comparing(Student::getNazwisko, napisy)
				.thenComparing(Student::getImie, napisy);

		// razem z pokojami, bo strona czyta numery pokoi po zamknięciu transakcji;
		// repozytorium może zwrócić listę, której nie wolno zmieniać, więc sortujemy kopię
		List<Student> wczytani = new ArrayList<>(studentRepository.wszyscyZPokojami());
		wczytani.sort(kolejnosc);
		studenci = wczytani;
	}
}
