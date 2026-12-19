package org.wojtekz.akademik.namedbean;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import jakarta.faces.application.FacesMessage;
import jakarta.validation.Validator;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.primefaces.event.RowEditEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import org.wojtekz.akademik.core.PolskaKolejnosc;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;

/**
 * Obsługa strony pokoi w JSF.
 * <p>
 * Dane pokoju (numer i liczbę miejsc) sprawdzamy na serwerze przed każdym zapisem, także
 * gdy formularz ma już {@code required}: przeglądarce nie można ufać. Błędne dane dają
 * komunikat, a nie stronę błędu, bo użytkownik może je poprawić (zasada z kroku 2.6,
 * punkt B2 audytu po Etapie 2).
 *
 * @author Wojciech Zaręba
 *
 */
@Component
@Scope("session")
public class PokojBean implements Serializable {
	private static final long serialVersionUID = 1L;
	private static final Logger logg = LogManager.getLogger();
	
	private transient List<Pokoj> pokoje;
	private transient Pokoj wybranyPokoj;
	
	private transient String numerPokoju;
	// Integer, a nie int, żeby puste pole okienka było puste, a nie pokazywało 0
	private transient Integer liczbaMiejsc;
	
	private transient PokojRepository pokojRepository;
	private transient StudentRepository studentRepository;
	private transient Messagesy komunikaty;
	private transient Validator walidator;


	public Pokoj getWybranyPokoj() {
		return wybranyPokoj;
	}

	public void setWybranyPokoj(Pokoj wybranyPokoj) {
		this.wybranyPokoj = wybranyPokoj;
	}

	public String getNumerPokoju() {
		return numerPokoju;
	}

	public void setNumerPokoju(String numerPokoju) {
		this.numerPokoju = numerPokoju;
	}

	public Integer getLiczbaMiejsc() {
		return liczbaMiejsc;
	}

	public void setLiczbaMiejsc(Integer liczbaMiejsc) {
		this.liczbaMiejsc = liczbaMiejsc;
	}

	@Autowired
	public void setPokojRepository(PokojRepository pokojRepository) {
		this.pokojRepository = pokojRepository;
	}
	
	@Autowired
	public void setStudentRepository(StudentRepository studentRepository) {
		this.studentRepository = studentRepository;
	}

	@Autowired
	public void setWalidator(Validator walidator) {
		this.walidator = walidator;
	}

	@Autowired
	public void setMessagesy(Messagesy komunikaty) {
		this.komunikaty = komunikaty;
	}

	
	/**
	 * Pobranie pokoi z bazy.
	 * <p><b>Bardzo ważna wiedza tajemna:</b>
	 * nie odtwarzamy pokoi z bazy za każdym razem, gdy zawoła je stronka, a jedynie
	 * wtedy, gdy lista jest nullem. Edycja wierszy w tabeli PrimeFaces potrzebuje tej samej
	 * listy między kliknięciami. Na nowo z bazy lista wczytuje się przy każdym wejściu
	 * na stronę, przez {@link #wczytaj()}.
	 * 
	 * @return pokoje z bazy, jeśli to konieczne
	 */
	public List<Pokoj> getPokoje() {
		
		if (pokoje == null) {
			wczytaj();
		}
		
		return pokoje;
	}

	/**
	 * Zwraca listę pokoi jako linie metody Pokoj.toString().
	 * 
	 * @return lista pokoi do wyświetlenia bezpośrednio na stronce
	 * 
	 */
	public List<String> pobierzPokoje() {
		logg.trace("-----------> pobierzPokoje start");
		List<String> pobranePok = new ArrayList<>();
		
		for (Pokoj ss : getPokoje()) {
			pobranePok.add(ss.toString());
		}
		
		logg.trace("-----------> mamy pokoje dla stronki");
		return pobranePok;
	}
	
	
	/**
	 * Reakcja na zdarzenie edycji rekordu. Wyświetla komunikat i zapisuje rekord do bazy.
	 * <p>
	 * Pokoju, w którym ktoś mieszka, nie zmieniamy: zmniejszenie liczby miejsc mogłoby
	 * zostawić w nim więcej mieszkańców niż miejsc. Dawniej edycja po cichu wykwaterowywała
	 * wszystkich mieszkańców (dopisane do punktu B2 audytu po Etapie 2, 15.11.2026).
	 *
	 * @param event zdarzenie edycji z komponentu p:cellEditor
	 */
	public void onRowEdit(RowEditEvent<Pokoj> event) {
		logg.debug("---> początek onRowEdit dla zdarzenia {}", event);
		Pokoj pokoj = event.getObject();

		// stan z bazy, a nie z listy na ekranie, która mogła się zestarzeć
		int mieszkancow = studentRepository.findByPokoj(pokoj).size();
		List<String> bledy;
		if (mieszkancow > 0) {
			bledy = List.of("Nie można zmienić tego pokoju, bo ktoś w nim mieszka (liczba mieszkańców: "
					+ mieszkancow + "). Najpierw opróżnij akademik.");
		} else {
			pokoj.setNumerPokoju(bezSpacji(pokoj.getNumerPokoju()));
			bledy = bledyDanychPokoju(pokoj);
		}
		if (!bledy.isEmpty()) {
			bledy.forEach(blad -> komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Edycja", blad, null));
			// obiekt w liście ma już błędny wpis z formularza; przy następnym
			// wyświetleniu lista wczyta się na nowo z bazy, gdzie dane są nietknięte
			pokoje = null;
			return;
		}

		logg.debug("---> przed zapisaniem pokoju {}", pokoj);
		pokojRepository.save(pokoj);
		komunikaty.addMessage("Edycja", "Zapisany " + pokoj.toString());
	}
	
	/**
	 * Reakcja na zdarzenie anulowania edycji. Tylko wyświetla komunikat.
	 * 
	 * @param event zdarzenie anulowania edycji z komponentu p:cellEditor
	 */
	public void onRowCancel(RowEditEvent<Pokoj> event) {
		komunikaty.addMessage("Edycja anulowana", String.valueOf(event.getObject().getId()));
	}
	
	
	/**
	 * Nowy rekord. Metoda wywoływana w okienku nowego pokoju.
	 * Tworzy pokój z danych przekazanych z formatki i zapisuje rekord w bazie;
	 * ID nadaje sekwencja bazy przy zapisie. Po zapisie lista wczytuje się na nowo,
	 * więc nowy pokój stoi od razu na swoim miejscu według numeru.
	 * <p>
	 * Przy błędzie w danych żądanie jest oznaczone jako nieudane, więc okienko zostaje
	 * otwarte i pokazuje komunikaty.
	 */
	public void onAddNew() {
		logg.debug("-----> dodanie nowego pokoju");
		Pokoj nowyPokoj = new Pokoj();
		// ID nada sekwencja bazy przy zapisie
		// brak liczby (formularz ma required, ale przeglądarce nie można ufać) to 0, które odrzuci walidacja
		nowyPokoj.setLiczbaMiejsc(this.liczbaMiejsc == null ? 0 : this.liczbaMiejsc);
		nowyPokoj.setNumerPokoju(bezSpacji(this.numerPokoju));
		List<String> bledy = bledyDanychPokoju(nowyPokoj);
		if (!bledy.isEmpty()) {
			bledy.forEach(blad -> komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Tworzenie", blad, null));
			komunikaty.oznaczNiepowodzenie();
			return;
		}
		// zapis do bazy; save zwraca obiekt z ID nadanym przez sekwencję
		logg.debug("-----> zapis pokoju {} do bazy", nowyPokoj.getNumerPokoju());
		nowyPokoj = pokojRepository.save(nowyPokoj);
		wczytaj();
		komunikaty.addMessage("Tworzenie", "Nowy pokój " + nowyPokoj.toString());
		logg.info("-----> Dodany pokój {}", nowyPokoj.getNumerPokoju());
		anulujNowy();
	}


	/**
	 * Czyści pola okienka nowego pokoju, gdy użytkownik je zamyka bez zapisu.
	 */
	public void anulujNowy() {
		this.numerPokoju = null;
		this.liczbaMiejsc = null;
	}

	/**
	 * Usuwa pokój przez kliknięcie przycisku. Usuwa pokój z listy pokoi utworzonej na potrzeby
	 * obsługi formatki oraz z bazy danych, z tabeli pokoi. Pytanie o potwierdzenie zadaje strona,
	 * a metoda wyświetla komunikat z wynikiem.
	 * <p>
	 * Pokoju, w którym ktoś mieszka, nie kasujemy: zamiast błędu klucza obcego z bazy jest
	 * komunikat (punkt B2 audytu po Etapie 2). Inny błąd kasowania to gruby błąd i trafia
	 * na stronę błędu. Komunikaty i tabelę odświeża atrybut {@code update} przycisku na stronie.
	 */
	public void deletePokoj() {
		logg.debug("-----> usunięcie pokoju");
		int mieszkancow = studentRepository.findByPokoj(this.wybranyPokoj).size();
		if (mieszkancow > 0) {
			komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Usunięcie",
					"Nie można usunąć pokoju " + this.wybranyPokoj.getNumerPokoju()
					+ ", bo ktoś w nim mieszka (liczba mieszkańców: " + mieszkancow
					+ "). Najpierw opróżnij akademik.", null);
			return;
		}
		pokojRepository.delete(this.wybranyPokoj);
		komunikaty.addMessage("Usunięcie", "Usunięto pokój " + this.wybranyPokoj.getNumerPokoju());
		this.pokoje.remove(this.wybranyPokoj);
		this.wybranyPokoj = null;
	}

	/**
	 * Sprawdza pokój przed zapisem: najpierw reguły z adnotacji encji (numer, liczba miejsc),
	 * a przy poprawnych danych także to, czego walidator nie sprawdzi bez bazy, czyli
	 * czy numer nie jest już zajęty przez inny pokój.
	 *
	 * @param pokoj pokój z numerem bez spacji na brzegach; nowy pokój ma {@code id = 0},
	 *        a edytowany nie jest uznawany za duplikat samego siebie
	 * @return komunikaty dla użytkownika; pusta lista, gdy dane są poprawne
	 */
	private List<String> bledyDanychPokoju(Pokoj pokoj) {
		List<String> bledy = Walidacja.komunikaty(walidator, pokoj);
		if (!bledy.isEmpty()) {
			return bledy;
		}
		boolean zajety = pokojRepository.findByNumerPokoju(pokoj.getNumerPokoju()).stream()
				.anyMatch(inny -> inny.getId() != pokoj.getId());
		return zajety ? List.of("Pokój o numerze " + pokoj.getNumerPokoju() + " już jest") : List.of();
	}

	/** @return napis bez spacji na początku i końcu; {@code null} zostaje {@code null} */
	private static String bezSpacji(String napis) {
		return napis == null ? null : napis.strip();
	}


	/**
	 * Wczytuje pokoje z bazy na nowo (audyt po Etapie 2, punkt A3). Strona woła tę metodę
	 * przez {@code <f:viewAction>} przy każdym wejściu na nią, więc po imporcie, kwaterowaniu
	 * czy zmianach na innym ekranie lista nie jest już nieaktualna. Między kliknięciami
	 * na tej samej stronie (AJAX) lista zostaje w sesji, bo edycja wierszy w tabeli
	 * PrimeFaces potrzebuje tej samej listy między żądaniami.
	 * <p>
	 * Pokoje są uporządkowane według numeru w kolejności {@link PolskaKolejnosc}, tak jak
	 * na stronie głównej, więc kolejność nie zależy od bazy.
	 */
	public void wczytaj() {
		logg.debug("-----> wczytanie pokoi z bazy");
		// razem z mieszkańcami: strona sprawdza, czy pokój jest pusty, już po zamknięciu transakcji;
		// repozytorium może zwrócić listę, której nie wolno zmieniać, więc sortujemy kopię
		List<Pokoj> wczytane = new ArrayList<>(pokojRepository.wszystkieZMieszkancami());
		wczytane.sort(Comparator.comparing(Pokoj::getNumerPokoju, PolskaKolejnosc.napisow()));
		pokoje = wczytane;
	}
}
