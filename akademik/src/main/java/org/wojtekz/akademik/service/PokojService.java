package org.wojtekz.akademik.service;

import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.hibernate.Hibernate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.wojtekz.akademik.core.BialeZnaki;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;

/**
 * Dodawanie, zmiana i usuwanie pokoi razem z regułami, które ich pilnują.
 * <p>
 * Każda publiczna metoda działa w jednej transakcji ({@link Transactional} na klasie),
 * więc sprawdzenie (np. czy w pokoju ktoś mieszka) i zapis widzą ten sam stan bazy.
 * Przy domyślnej izolacji transakcji to zawęża, ale nie wyklucza wyścigu z równoległym
 * kwaterowaniem; przy usuwaniu ostatnią zaporą jest klucz obcy w bazie.
 * <p>
 * Błędy w danych wracają w {@link WynikZapisu} jako komunikaty dla użytkownika;
 * bean {@code PokojBean} tylko je wyświetla.
 * <p>
 * Zmiana i usunięcie wysyłają polecenie do bazy od razu ({@code flush}), a nie dopiero przy
 * zatwierdzaniu transakcji. Wykryty przy zatwierdzaniu konflikt z cudzą zmianą menedżer JTA
 * zgłosiłby jako ogólny {@code UnexpectedRollbackException}, a tak bean dostaje
 * {@code OptimisticLockingFailureException}, który mówi, co się stało.
 * <p>
 * Wszystkie metody zmieniają dane, więc {@code @PreAuthorize} stoi na klasie: wołać je może
 * tylko użytkownik z rolą KIEROWNIK, a inny dostaje {@code AccessDeniedException}.
 *
 * @author Wojciech Zaręba
 */
@Service
@Transactional
@PreAuthorize("hasRole('KIEROWNIK')")
public class PokojService {
	private static final Logger logg = LogManager.getLogger();

	private final PokojRepository pokojRepo;
	private final StudentRepository studentRepo;
	private final WalidatorEncji walidatorEncji;

	public PokojService(PokojRepository pokojRepo, StudentRepository studentRepo, WalidatorEncji walidatorEncji) {
		this.pokojRepo = pokojRepo;
		this.studentRepo = studentRepo;
		this.walidatorEncji = walidatorEncji;
	}

	/**
	 * Dodaje nowy pokój. ID nadaje sekwencja bazy przy zapisie.
	 *
	 * @param numerPokoju numer z formularza; białe znaki zwija {@link BialeZnaki#zwin}
	 * @param liczbaMiejsc liczba miejsc z formularza; brak (formularz ma {@code required},
	 *        ale przeglądarce nie można ufać) to 0, które odrzuci walidacja
	 * @return wynik z zapisanym pokojem albo z błędami w danych
	 */
	public WynikZapisu<Pokoj> dodaj(String numerPokoju, Integer liczbaMiejsc) {
		Pokoj nowy = new Pokoj();
		nowy.setNumerPokoju(BialeZnaki.zwin(numerPokoju));
		nowy.setLiczbaMiejsc(liczbaMiejsc == null ? 0 : liczbaMiejsc);
		List<String> bledy = bledyDanych(nowy);
		if (!bledy.isEmpty()) {
			return new WynikZapisu<>(nowy, bledy);
		}
		Pokoj zapisany = pokojRepo.save(nowy);
		logg.info("-----> Dodany pokój {}", zapisany.getNumerPokoju());
		return WynikZapisu.udany(zapisany);
	}

	/**
	 * Zapisuje zmieniony pokój.
	 * <p>
	 * Pokoju, w którym ktoś mieszka, nie zmieniamy: zmniejszenie liczby miejsc mogłoby
	 * zostawić w nim więcej mieszkańców niż miejsc. Liczba mieszkańców pochodzi z bazy,
	 * a nie z listy na ekranie, która mogła się zestarzeć.
	 *
	 * @param pokoj pokój ze zmienionymi danymi; zwinięcie białych znaków w numerze zmienia ten obiekt
	 * @return wynik z zapisanym pokojem w nowej wersji i z wczytaną (pustą) listą mieszkańców
	 *         albo z błędami w danych
	 * @throws org.springframework.dao.OptimisticLockingFailureException gdy ktoś zmienił albo usunął
	 *         ten rekord, odkąd go wczytano
	 */
	public WynikZapisu<Pokoj> zmien(Pokoj pokoj) {
		int mieszkancow = studentRepo.findByPokoj(pokoj).size();
		if (mieszkancow > 0) {
			return new WynikZapisu<>(pokoj, List.of("Nie można zmienić tego pokoju, bo ktoś w nim mieszka"
					+ " (liczba mieszkańców: " + mieszkancow + "). Najpierw opróżnij akademik."));
		}
		pokoj.setNumerPokoju(BialeZnaki.zwin(pokoj.getNumerPokoju()));
		List<String> bledy = bledyDanych(pokoj);
		if (!bledy.isEmpty()) {
			return new WynikZapisu<>(pokoj, bledy);
		}
		logg.debug("---> zapis zmienionego pokoju {}", pokoj);
		Pokoj zapisany = pokojRepo.saveAndFlush(pokoj);
		// strona sprawdza po zamknięciu transakcji, czy pokój jest pusty
		Hibernate.initialize(zapisany.getZakwaterowani());
		return WynikZapisu.udany(zapisany);
	}

	/**
	 * Usuwa pokój. Pokoju, w którym ktoś mieszka, nie kasujemy: zamiast błędu klucza
	 * obcego z bazy jest komunikat.
	 *
	 * @param pokoj usuwany pokój
	 * @return wynik z usuniętym pokojem albo z błędem
	 * @throws org.springframework.dao.OptimisticLockingFailureException gdy ktoś zmienił albo usunął
	 *         ten rekord, odkąd go wczytano
	 */
	public WynikZapisu<Pokoj> usun(Pokoj pokoj) {
		int mieszkancow = studentRepo.findByPokoj(pokoj).size();
		if (mieszkancow > 0) {
			return new WynikZapisu<>(pokoj, List.of("Nie można usunąć pokoju " + pokoj.getNumerPokoju()
					+ ", bo ktoś w nim mieszka (liczba mieszkańców: " + mieszkancow
					+ "). Najpierw opróżnij akademik."));
		}
		pokojRepo.delete(pokoj);
		pokojRepo.flush();
		logg.info("-----> Usunięty pokój {}", pokoj.getNumerPokoju());
		return WynikZapisu.udany(pokoj);
	}

	/**
	 * Sprawdza pokój przed zapisem: najpierw reguły z adnotacji encji (numer, liczba miejsc),
	 * a przy poprawnych danych także to, czego walidator nie sprawdzi bez bazy, czyli
	 * czy numer nie jest już zajęty przez inny pokój.
	 *
	 * @param pokoj pokój z numerem po zwinięciu białych znaków; nowy pokój ma {@code id = 0},
	 *        a edytowany nie jest uznawany za duplikat samego siebie
	 * @return komunikaty dla użytkownika; pusta lista, gdy dane są poprawne
	 */
	private List<String> bledyDanych(Pokoj pokoj) {
		List<String> bledy = walidatorEncji.bledy(pokoj);
		if (!bledy.isEmpty()) {
			return bledy;
		}
		boolean zajety = pokojRepo.findByNumerPokoju(pokoj.getNumerPokoju()).stream()
				.anyMatch(inny -> inny.getId() != pokoj.getId());
		return zajety ? List.of("Pokój o numerze " + pokoj.getNumerPokoju() + " już jest") : List.of();
	}
}
