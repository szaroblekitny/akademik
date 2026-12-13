package org.wojtekz.akademik.namedbean;

import java.io.Serializable;
import java.util.List;

import jakarta.faces.application.FacesMessage;
import jakarta.validation.Validator;


import org.apache.logging.log4j.Logger;
import org.primefaces.event.RowEditEvent;
import org.apache.logging.log4j.LogManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.repo.StudentRepository;

/**
 * Obsługa studentów od strony aplikacji JSF.
 * 
 * @author Wojciech Zaręba
 *
 */
@Component
@Scope("session")
public class StudentBean implements Serializable {
	private static final long serialVersionUID = 297092190215801549L;
	private static final Logger logg = LogManager.getLogger();

	private transient List<Student> studenci;
	
	// dane dodane w celu dodania studenta do listy
	private transient String imie;
	private transient String nazwisko;
	private transient Plec plec;
	
	private transient Messagesy komunikaty;
	private transient StudentRepository studentRepository;
	private transient Validator walidator;
	
	@Autowired
	public void setMessagesy(Messagesy komunikaty) {
		this.komunikaty = komunikaty;
	}
	
	@Autowired
	public void setWalidator(Validator walidator) {
		this.walidator = walidator;
	}

	@Autowired
	public void setStudentRepo(StudentRepository studentRepo) {
		this.studentRepository = studentRepo;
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
	 * Lista studentów dla PrimeFaces. Brana z bazy <b>tylko</b>
	 * w przypadku, gdy jest nullem. 
	 * 
	 * @return po prostu wszyscy studenci jako lista
	 */
	public List<Student> getStudenci() {
		logg.trace("---------> początek getStudenci");
		if (studenci == null) {
			wczytaj();
		}
		return studenci;
	}
		
	/**
	 * Reakcja na zdarzenie edycji rekordu. Wyświetla komunikat i zapisuje poprawiony
	 * rekord do bazy.
	 * <p>
	 * Zakwaterowanego studenta nie zmieniamy, bo zmiana danych (np. płci) mogłaby nie pasować
	 * do pokoju, w którym mieszka. Strona pokazuje wtedy wyszarzony ołówek, ale bean sprawdza
	 * stan w bazie sam, bo lista na ekranie mogła się zestarzeć.
	 * 
	 * @param event zdarzenie edycji z komponentu p:cellEditor
	 */
	public void onRowEdit(RowEditEvent<Student> event) {
		Student student = event.getObject();

		// stan z bazy, a nie z listy na ekranie, która mogła się zestarzeć
		boolean zakwaterowany = studentRepository.findById(student.getId())
				.map(zBazy -> zBazy.getPokoj() != null)
				.orElse(false);
		List<String> bledy;
		if (zakwaterowany) {
			bledy = List.of("Nie można zmienić danych zakwaterowanego studenta. Najpierw opróżnij akademik.");
		} else {
			student.setImie(bezSpacji(student.getImie()));
			student.setNazwisko(bezSpacji(student.getNazwisko()));
			bledy = Walidacja.komunikaty(walidator, student);
		}
		if (!bledy.isEmpty()) {
			bledy.forEach(blad -> komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Edycja studenta", blad, null));
			// obiekt w liście ma już błędny wpis z formularza; przy następnym
			// wyświetleniu lista wczyta się na nowo z bazy, gdzie dane są nietknięte
			studenci = null;
			return;
		}
		// w bazie student nie ma pokoju; obiekt z listy mógł mieć nieaktualny,
		// a zapis przywróciłby go w bazie
		student.setPokoj(null);
		studentRepository.save(student);
		komunikaty.addMessage("Edycja studenta", "Zapisany " + student.toString());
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
	 * Nowy rekord. Metoda wywoływana w panelu tworzenia nowego studenta.
	 * Tworzy studenta z danych przekazanych z formatki i zapisuje rekord w bazie;
	 * ID nadaje sekwencja bazy przy zapisie.
	 * 
	 */
	public void onAddNew() {
		logg.debug("--------> dodanie nowego studenta");
		Student nowy = new Student();
		// ID nada sekwencja bazy przy zapisie
		nowy.setImie(bezSpacji(this.imie));
		nowy.setNazwisko(bezSpacji(this.nazwisko));
		nowy.setPlec(this.plec);
		// Formularz ma required="true", ale serwer sprawdza sam, bo przeglądarce nie można
		// ufać: bez płci kwaterowanie pominęłoby studenta, a eksport i raporty nie przeszłyby
		// przez schemat.
		List<String> bledy = Walidacja.komunikaty(walidator, nowy);
		if (!bledy.isEmpty()) {
			bledy.forEach(blad -> komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Tworzenie", blad, null));
			return;
		}
		// zapis do bazy; save zwraca obiekt z ID nadanym przez sekwencję, i ten trafia na listę
		nowy = studentRepository.save(nowy);
		studenci.add(nowy);
		komunikaty.addMessage("Tworzenie", "Nowy student " + nowy.toString());
		logg.info("-----> Nowy student {} zapisany", nowy.getId());
		this.imie = null;
		this.nazwisko = null;
		this.plec = null;
	}
	

	/**
	 * Obcina spacje na brzegach, bo takie dane trafiają do bazy. Długość sprawdza walidator
	 * już na obciętym napisie, a napis z samych spacji staje się pusty; schemat pliku danych
	 * ({@code xs:token}) i tak by go odrzucił, więc taki student psułby potem eksport.
	 *
	 * @param napis napis z formularza
	 * @return napis bez spacji na początku i końcu; {@code null} zostaje {@code null}
	 */
	private static String bezSpacji(String napis) {
		return napis == null ? null : napis.strip();
	}

	/**
	 * Wczytuje studentów z bazy na nowo (audyt po Etapie 2, punkt A3). Strona woła tę metodę
	 * przez {@code <f:viewAction>} przy każdym wejściu na nią, więc po imporcie, kwaterowaniu
	 * czy zmianach na innym ekranie lista nie jest już nieaktualna. Między kliknięciami
	 * na tej samej stronie (AJAX) lista zostaje w sesji, bo edycja wierszy w tabeli
	 * PrimeFaces potrzebuje tej samej listy między żądaniami.
	 */
	public void wczytaj() {
		logg.debug("---------> wczytanie studentów z bazy");
		studenci = studentRepository.findAll();
	}
}
