package org.wojtekz.akademik.namedbean;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import jakarta.faces.application.FacesMessage;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.primefaces.event.RowEditEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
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
	private static Logger logg = LogManager.getLogger();
	
	private transient List<Pokoj> pokoje;
	private transient Pokoj wybranyPokoj;
	
	private transient String numerPokoju;
	private transient int liczbaMiejsc;
	
	private transient PokojRepository pokojRepository;
	private transient StudentRepository studentRepository;
	private transient Messagesy komunikaty;

	/** Najdłuższy numer pokoju: tyle przyjmuje kolumna w bazie i schemat pliku danych. */
	static final int MAKS_DLUGOSC_NUMERU = 5;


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

	public int getLiczbaMiejsc() {
		return liczbaMiejsc;
	}

	public void setLiczbaMiejsc(int liczbaMiejsc) {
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
		String blad = mieszkancow > 0
				? "Nie można zmienić tego pokoju, bo ktoś w nim mieszka (liczba mieszkańców: "
						+ mieszkancow + "). Najpierw opróżnij akademik."
				: bladDanychPokoju(pokoj.getNumerPokoju(), pokoj.getLiczbaMiejsc(), pokoj.getId());
		if (blad != null) {
			komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Edycja", blad, null);
			// obiekt w liście ma już błędny wpis z formularza; przy następnym
			// wyświetleniu lista wczyta się na nowo z bazy, gdzie dane są nietknięte
			pokoje = null;
			return;
		}
		pokoj.setNumerPokoju(pokoj.getNumerPokoju().strip());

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
	 * Nowy rekord. Metoda wywoływana w panelu tworzenia nowego pokoju strony pokoj.xhtml.
	 * Tworzy pokój, nadaje mu ID, dopisuje resztę danych przekazanych
	 * z formatki i zapisuje rekord w bazie.
	 * 
	 */
    public void onAddNew() {
    	logg.debug("-----> dodanie nowego pokoju");
    	String blad = bladDanychPokoju(this.numerPokoju, this.liczbaMiejsc, null);
    	if (blad != null) {
    		komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Tworzenie", blad, null);
    		return;
    	}
    	Pokoj nowyPokoj = new Pokoj();
    	// MAX(id) z pustej tabeli to null, więc pierwszy pokój dostaje 1 (punkt B2 audytu);
    	// rozwiązanie tymczasowe, w kroku 3.3 ID nada sekwencja bazy
    	Long ostatnieId = pokojRepository.findLastId();
    	nowyPokoj.setId(ostatnieId == null ? 1L : ostatnieId + 1L);
    	nowyPokoj.setLiczbaMiejsc(this.liczbaMiejsc);
    	nowyPokoj.setNumerPokoju(this.numerPokoju.strip());
    	pokoje.add(nowyPokoj);
        komunikaty.addMessage("Tworzenie", "Nowy pokój " + nowyPokoj.toString());
        // zapis do bazy
        logg.debug("-----> zapis pokoju {} do bazy", nowyPokoj.getNumerPokoju());
        pokojRepository.save(nowyPokoj);
        logg.info("-----> Dodany pokój {}", nowyPokoj.getNumerPokoju());
        this.numerPokoju = null;
        this.liczbaMiejsc = 0;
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
	 * Sprawdza numer i liczbę miejsc pokoju przed zapisem.
	 *
	 * @param numer numer z formularza; liczy się bez spacji na początku i końcu
	 * @param miejsca liczba miejsc z formularza
	 * @param idPokoju ID edytowanego pokoju, żeby nie uznać go za duplikat samego siebie;
	 *        {@code null} dla nowego pokoju
	 * @return komunikat dla użytkownika albo {@code null}, gdy dane są poprawne
	 */
	private String bladDanychPokoju(String numer, int miejsca, Long idPokoju) {
		if (numer == null || numer.isBlank()) {
			return "Podaj numer pokoju";
		}
		String bezSpacji = numer.strip();
		if (bezSpacji.length() > MAKS_DLUGOSC_NUMERU) {
			return "Numer pokoju może mieć najwyżej " + MAKS_DLUGOSC_NUMERU + " znaków";
		}
		boolean zajety = pokojRepository.findByNumerPokoju(bezSpacji).stream()
				.anyMatch(inny -> idPokoju == null || inny.getId() != idPokoju);
		if (zajety) {
			return "Pokój o numerze " + bezSpacji + " już jest";
		}
		if (miejsca < 1) {
			return "Liczba miejsc musi wynosić co najmniej 1";
		}
		return null;
	}


	/**
	 * Wczytuje pokoje z bazy na nowo (audyt po Etapie 2, punkt A3). Strona woła tę metodę
	 * przez {@code <f:viewAction>} przy każdym wejściu na nią, więc po imporcie, kwaterowaniu
	 * czy zmianach na innym ekranie lista nie jest już nieaktualna. Między kliknięciami
	 * na tej samej stronie (AJAX) lista zostaje w sesji, bo edycja wierszy w tabeli
	 * PrimeFaces potrzebuje tej samej listy między żądaniami.
	 */
	public void wczytaj() {
		logg.debug("-----> wczytanie pokoi z bazy");
		pokoje = pokojRepository.findAll();
	}
}
