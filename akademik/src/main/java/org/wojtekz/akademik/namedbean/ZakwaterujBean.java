package org.wojtekz.akademik.namedbean;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.application.FacesMessage.Severity;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import org.wojtekz.akademik.core.Akademik;
import org.wojtekz.akademik.core.PolskaKolejnosc;
import org.wojtekz.akademik.core.WynikKwaterowania;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.repo.StudentRepository;

/**
 * Bean do obsługi kwaterowania - wypełniania tabelki Kwaterunek.
 * Robi to metoda {@link org.wojtekz.akademik.core.Akademik#zakwateruj}
 * wywoływana w tym komponencie.
 * 
 * @author Wojciech Zaręba
 *
 */
@Component
// Zakres żądania, a nie sesji (punkt C4 audytu po Etapie 2): bean nie ma stanu, który
// trzeba pamiętać między żądaniami, a lista studentów ma być świeża przy każdym
// wyświetleniu strony, liczona raz na żądanie
@Scope("request")
public class ZakwaterujBean implements Serializable {
	private static final long serialVersionUID = 1L;
	private static final Logger logg = LogManager.getLogger();

	/** Lista dla tabeli na stronie głównej, wczytana przy pierwszym wywołaniu gettera. */
	private transient List<Student> studenci;

	private transient StudentRepository studentRepository;
	private transient Messagesy komunikaty;
	private transient Akademik akademik;
	
	/**
	 * Wstawia klasę {@link org.wojtekz.akademik.core.Akademik} do tego komponentu.
	 * 
	 * @param akad klasa, która wykona zadanie zakwaterowania studentów
	 */
	@Autowired
	public void setAkademik(Akademik akad) {
		logg.debug("-------> setAkademik {}", akad);
		this.akademik = akad;
	}
	
	/**
	 * Wstawia klasę {@link Messagesy} do tego komponentu. Potem używa do
	 * wyświetlenia komunikatów.
	 * 
	 * @param komunikaty klasa wyswietlająca komunikaty w kontekscie JSF
	 */
	@Autowired
	public void setMessagesy(Messagesy komunikaty) {
		this.komunikaty = komunikaty;
	}
	
	/**
	 * Wstawia klasę repozytorium studentów do tego komponentu.
	 * 
	 * @param studentRepository repozytorium studentów
	 */
	@Autowired
	public void setStudentRepository(StudentRepository studentRepository) {
		this.studentRepository = studentRepository;
	}
	
	/**
	 * Lista studentów dla strony głównej akademika (krok 2.7, issue #16): według numerów
	 * pokoi, w pokoju według nazwisk i imion, a studenci bez pokoju na końcu.
	 * <p>
	 * Sortuje Java, a nie baza ({@code ORDER BY}): {@link PolskaKolejnosc} (polski {@code Collator})
	 * daje tę samą kolejność liter w testach (HSQLDB), w Tomcacie (PostgreSQL) i w raporcie
	 * kwaterunku, niezależnie od ustawień bazy. Przy kilkuset studentach sortowanie
	 * w pamięci nic nie kosztuje.
	 *
	 * @return wszyscy studenci w kolejności do wyświetlenia
	 */
	public List<Student> getStudenci() {
		// JSF woła ten getter kilka razy przy jednym rysowaniu strony (punkt C4 audytu),
		// a bean żyje jedno żądanie, więc lista idzie z bazy raz na wyświetlenie strony
		if (studenci == null) {
			studenci = wczytajStudentow();
		}
		return studenci;
	}

	private List<Student> wczytajStudentow() {
		logg.debug("-----------> pobieram studentów do wyświetlenia");
		// nowy komparator przy każdym wywołaniu (Collator nie jest bezpieczny wielowątkowo,
		// a bean jest sesyjny); student bez pokoju (numer null) idzie na koniec
		Comparator<String> napisy = PolskaKolejnosc.napisow();
		Comparator<Student> kolejnosc = Comparator
				.comparing(ZakwaterujBean::numerPokoju, napisy)
				.thenComparing(Student::getNazwisko, napisy)
				.thenComparing(Student::getImie, napisy);

		// razem z pokojami, bo strona czyta numery pokoi po zamknięciu transakcji;
		// repozytorium może zwrócić listę, której nie wolno zmieniać, więc sortujemy kopię
		List<Student> wynik = new ArrayList<>(studentRepository.wszyscyZPokojami());
		wynik.sort(kolejnosc);
		return wynik;
	}

	/** @return numer pokoju studenta albo {@code null}, gdy student nie ma pokoju */
	private static String numerPokoju(Student student) {
		return student.getPokoj() == null ? null : student.getPokoj().getNumerPokoju();
	}
	
	/**
	 * Pobiera klasę {@link org.wojtekz.akademik.core.Akademik} z tego komponentu.
	 * 
	 * @return zwracana klasa
	 */
	public Akademik getAkademik() {
		return this.akademik;
	}
	
	/**
	 * Wywołuje metodę {@link org.wojtekz.akademik.core.Akademik#zakwaterujOdNowa}
	 * (opróżnienie i kwaterowanie w jednej transakcji) i wyświetla meldunek z wyniku:
	 * jako informację, gdy każdy student dostał pokój, a jako błąd, gdy ktoś został bez pokoju.
	 */
	public void zakwateruj() {
		logg.debug("------> zakwateruj w Beanie");
		WynikKwaterowania wynik = akademik.zakwaterujOdNowa();
		// przydziały się zmieniły, więc lista wczytana wcześniej w tym żądaniu jest nieaktualna
		studenci = null;
		Severity poziom = wynik.udane() ? FacesMessage.SEVERITY_INFO : FacesMessage.SEVERITY_ERROR;
		komunikaty.addMessage(poziom, "Kwaterowanie", wynik.komunikat(), null);
	}

	/**
	 * Wywołuje metodę {@link org.wojtekz.akademik.core.Akademik#oproznij}
	 * i wyświetla stosowny komunikat.
	 */
	public void oproznij() {
		logg.debug("------> oproznij w Beanie");
		akademik.oproznij();
		studenci = null;
		komunikaty.addMessage("Opróżnianie", "Akademik opróżniony");
	}

}
