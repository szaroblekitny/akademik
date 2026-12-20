package org.wojtekz.akademik.service;

import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.repo.StudentRepository;

/**
 * Dodawanie, zmiana i usuwanie studentów razem z regułami, które ich pilnują.
 * <p>
 * Każda publiczna metoda działa w jednej transakcji ({@link Transactional} na klasie),
 * więc sprawdzenie, czy student jest zakwaterowany, i zapis widzą ten sam stan bazy.
 * <p>
 * Błędy w danych wracają w {@link WynikZapisu} jako komunikaty dla użytkownika;
 * bean {@code StudentBean} tylko je wyświetla. Log zawiera ID studentów, a nie ich nazwiska.
 * <p>
 * Wszystkie metody zmieniają dane, więc {@code @PreAuthorize} stoi na klasie: wołać je może
 * tylko użytkownik z rolą KIEROWNIK, a inny dostaje {@code AccessDeniedException}.
 *
 * @author Wojciech Zaręba
 */
@Service
@Transactional
@PreAuthorize("hasRole('KIEROWNIK')")
public class StudentService {
	private static final Logger logg = LogManager.getLogger();

	private final StudentRepository studentRepo;
	private final WalidatorEncji walidatorEncji;

	public StudentService(StudentRepository studentRepo, WalidatorEncji walidatorEncji) {
		this.studentRepo = studentRepo;
		this.walidatorEncji = walidatorEncji;
	}

	/**
	 * Dodaje nowego studenta. ID nadaje sekwencja bazy przy zapisie.
	 * <p>
	 * Formularz ma {@code required="true"}, ale usługa sprawdza dane sama, bo przeglądarce
	 * nie można ufać: bez płci kwaterowanie pominęłoby studenta, a eksport i raporty
	 * nie przeszłyby przez schemat.
	 *
	 * @param imie imię z formularza; spacje na brzegach są obcinane
	 * @param nazwisko nazwisko z formularza; spacje na brzegach są obcinane
	 * @param plec płeć z formularza
	 * @return wynik z zapisanym studentem albo z błędami w danych
	 */
	public WynikZapisu<Student> dodaj(String imie, String nazwisko, Plec plec) {
		Student nowy = new Student();
		nowy.setImie(bezSpacji(imie));
		nowy.setNazwisko(bezSpacji(nazwisko));
		nowy.setPlec(plec);
		List<String> bledy = walidatorEncji.bledy(nowy);
		if (!bledy.isEmpty()) {
			return new WynikZapisu<>(nowy, bledy);
		}
		Student zapisany = studentRepo.save(nowy);
		logg.info("-----> Nowy student {} zapisany", zapisany.getId());
		return WynikZapisu.udany(zapisany);
	}

	/**
	 * Zapisuje zmienionego studenta.
	 * <p>
	 * Zakwaterowanego studenta nie zmieniamy, bo zmiana danych (np. płci) mogłaby nie pasować
	 * do pokoju, w którym mieszka. Stan pochodzi z bazy, a nie z listy na ekranie, która
	 * mogła się zestarzeć. Z tego samego powodu zapisany student nie ma pokoju: obiekt
	 * z listy mógł mieć nieaktualny, a zapis przywróciłby go w bazie.
	 *
	 * @param student student ze zmienionymi danymi; obcięcie spacji i usunięcie pokoju
	 *        zmieniają ten obiekt
	 * @return wynik z zapisanym studentem albo z błędami w danych
	 */
	public WynikZapisu<Student> zmien(Student student) {
		if (zakwaterowanyWBazie(student)) {
			return new WynikZapisu<>(student,
					List.of("Nie można zmienić danych zakwaterowanego studenta. Najpierw opróżnij akademik."));
		}
		student.setImie(bezSpacji(student.getImie()));
		student.setNazwisko(bezSpacji(student.getNazwisko()));
		List<String> bledy = walidatorEncji.bledy(student);
		if (!bledy.isEmpty()) {
			return new WynikZapisu<>(student, bledy);
		}
		student.setPokoj(null);
		return WynikZapisu.udany(studentRepo.save(student));
	}

	/**
	 * Usuwa studenta. Zakwaterowanego nie kasujemy, bo zostawiłby wolne miejsce w pokoju
	 * bez śladu w kwaterunku: zamiast tego jest komunikat.
	 *
	 * @param student usuwany student
	 * @return wynik z usuniętym studentem albo z błędem
	 */
	public WynikZapisu<Student> usun(Student student) {
		if (zakwaterowanyWBazie(student)) {
			return new WynikZapisu<>(student, List.of("Nie można usunąć zakwaterowanego studenta "
					+ student.getImie() + " " + student.getNazwisko() + ". Najpierw opróżnij akademik."));
		}
		studentRepo.delete(student);
		logg.info("-----> Usunięty student {}", student.getId());
		return WynikZapisu.udany(student);
	}

	/**
	 * Sprawdza w bazie, a nie na liście na ekranie, czy student mieszka w pokoju.
	 *
	 * @param student student z listy na ekranie
	 * @return {@code true}, gdy student jest w bazie i ma pokój
	 */
	private boolean zakwaterowanyWBazie(Student student) {
		return studentRepo.findById(student.getId())
				.map(zBazy -> zBazy.getPokoj() != null)
				.orElse(false);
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
}
