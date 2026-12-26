package org.wojtekz.akademik.service;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.wojtekz.akademik.core.Plikowanie;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.plik.DaneZPliku;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;

/**
 * Usługa przenosząca dane między plikiem XML a bazą: import (plik → baza)
 * i eksport (baza → plik). Plik ma format {@code /xsd/akademik.xsd}: jeden
 * dokument z pokojami i studentami, bez ID i bez przydziału pokoi.
 * Beany JSF obsługują ekran, a pracę zlecają tej usłudze.
 * <p>
 * {@link Transactional} na klasie: każda publiczna metoda wywołana z zewnątrz działa
 * w jednej transakcji. Spring nie zmienia tej klasy, tylko podaje innym beanom
 * <i>proxy</i>, czyli obiekt pośredniczący, który przed metodą otwiera transakcję,
 * a po niej ją zatwierdza albo, gdy poleciał wyjątek, wycofuje.
 * <p>
 * Uwaga na dwie pułapki {@code @Transactional}:
 * <ul>
 * <li>domyślnie wycofanie następuje tylko przy wyjątkach niekontrolowanych
 *     ({@code RuntimeException}, {@code Error}). U nas błędy pliku to
 *     {@code NieprawidlowyPlikException}, a błędy bazy to {@code DataAccessException}
 *     Springa. Oba dziedziczą po {@code RuntimeException}, więc oba wycofują transakcję;</li>
 * <li>wywołanie metody z wnętrza tej samej klasy ({@code this.importuj(...)})
 *     omija proxy, a więc i transakcję.</li>
 * </ul>
 * <p>
 * Zależności przychodzą przez konstruktor (pola {@code final}). Przy jednym
 * konstruktorze Spring (od wersji 4.3) wstrzykuje je bez adnotacji {@code @Autowired}.
 *
 * @author Wojciech Zaręba
 */
@Service
@Transactional
public class DaneService {
	private static final Logger logg = LogManager.getLogger();

	/** Kolejność w eksporcie. ID rosną w kolejności zapisu, więc jest taka jak w importowanym pliku. */
	private static final Sort WEDLUG_ID = Sort.by("id");

	private final Plikowanie plikowanie;
	private final PokojRepository pokojRepo;
	private final StudentRepository studentRepo;

	public DaneService(Plikowanie plikowanie, PokojRepository pokojRepo, StudentRepository studentRepo) {
		this.plikowanie = plikowanie;
		this.pokojRepo = pokojRepo;
		this.studentRepo = studentRepo;
	}

	/**
	 * Wczytuje plik z danymi i zastępuje nim dane w bazie: kasuje wszystkich
	 * studentów i wszystkie pokoje, a potem zapisuje rekordy z pliku.
	 * Import udaje się w całości albo wcale: kasowanie i zapis są w jednej transakcji,
	 * więc gdy któryś rekord się nie zapisze, w bazie zostają stare dane.
	 * <p>
	 * Plik nie zawiera ID; nadają je sekwencje bazy przy zapisie. Sekwencja nie wraca do 1
	 * po skasowaniu rekordów, więc nowe rekordy dostają kolejne numery, a nie te same co stare.
	 *
	 * @param in plik z danymi; metoda go nie zamyka
	 * @return ile pokoi i ilu studentów zapisano
	 * @throws org.wojtekz.akademik.plik.NieprawidlowyPlikException gdy plik nie spełnia schematu
	 * @throws org.springframework.security.access.AccessDeniedException gdy użytkownik nie ma roli KIEROWNIK
	 */
	@PreAuthorize("hasRole('KIEROWNIK')")
	public LiczbaRekordow importuj(InputStream in) {
		// najpierw cały plik: błąd formatu wychodzi, zanim cokolwiek skasujemy
		DaneZPliku dane = plikowanie.wczytajDane(in);

		// Najpierw studenci, bo wskazują pokoje (klucz obcy). deleteAllInBatch wysyła
		// jedno polecenie DELETE od razu, bez wczytywania encji do pamięci.
		studentRepo.deleteAllInBatch();
		pokojRepo.deleteAllInBatch();

		// pokoje przed studentami: student wskazuje pokój, który musi już mieć ID
		pokojRepo.saveAll(dane.pokoje());
		studentRepo.saveAll(dane.studenci());

		LiczbaRekordow wynik = new LiczbaRekordow(dane.pokoje().size(), dane.studenci().size());
		logg.info("----->>> Zaimportowano: {}", wynik);
		return wynik;
	}

	/**
	 * Zapisuje wszystkie pokoje i wszystkich studentów z bazy do jednego pliku.
	 * {@code readOnly = true}: transakcja tylko do odczytu, Hibernate nie musi
	 * śledzić zmian w obiektach. Pusta baza daje poprawny plik bez rekordów.
	 * <p>
	 * Rekordy są w kolejności ID, więc eksport zaraz po imporcie ma tę samą kolejność co plik,
	 * a zmiana jednego rekordu nie przestawia pozostałych.
	 *
	 * @param out cel zapisu; metoda go nie zamyka
	 * @return ile pokoi i ilu studentów zapisano do pliku
	 */
	@Transactional(readOnly = true)
	public LiczbaRekordow eksportuj(OutputStream out) {
		List<Pokoj> pokoje = pokojRepo.findAll(WEDLUG_ID);
		List<Student> studenci = studentRepo.findAll(WEDLUG_ID);
		plikowanie.zapiszDane(out, pokoje, studenci);

		LiczbaRekordow wynik = new LiczbaRekordow(pokoje.size(), studenci.size());
		logg.info("----->>> Wyeksportowano: {}", wynik);
		return wynik;
	}
}
