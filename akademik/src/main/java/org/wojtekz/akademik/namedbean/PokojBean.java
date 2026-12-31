package org.wojtekz.akademik.namedbean;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import jakarta.faces.application.FacesMessage;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.primefaces.event.RowEditEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Component;
import org.wojtekz.akademik.conf.ZakresWidoku;
import org.wojtekz.akademik.core.PolskaKolejnosc;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.service.PokojService;
import org.wojtekz.akademik.service.WynikZapisu;
import org.wojtekz.akademik.service.ZajetyNumerException;

/**
 * Obsługa strony pokoi w JSF.
 * <p>
 * Dodawanie, zmianę i usuwanie pokoi wraz z regułami robi {@link PokojService}; bean czyta
 * pola okienka, wyświetla komunikaty i odświeża listę na ekranie. Błędne dane dają
 * komunikat, a nie stronę błędu, bo użytkownik może je poprawić.
 * <p>
 * Każda karta przeglądarki ma własny egzemplarz ({@link ZakresWidoku}), więc lista i wybrany
 * pokój są zawsze te, które widać w tej karcie.
 *
 * @author Wojciech Zaręba
 *
 */
@Component
@Scope(ZakresWidoku.WIDOK)
public class PokojBean implements Serializable {
	private static final long serialVersionUID = 1L;
	private static final Logger logg = LogManager.getLogger();
	
	private transient List<Pokoj> pokoje;
	private transient Pokoj wybranyPokoj;
	
	private transient String numerPokoju;
	// Integer, a nie int, żeby puste pole okienka było puste, a nie pokazywało 0
	private transient Integer liczbaMiejsc;
	
	private transient PokojRepository pokojRepository;
	private transient PokojService pokojService;
	private transient Messagesy komunikaty;
	private transient Nawigacja nawigacja;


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
	public void setPokojService(PokojService pokojService) {
		this.pokojService = pokojService;
	}

	@Autowired
	public void setMessagesy(Messagesy komunikaty) {
		this.komunikaty = komunikaty;
	}

	@Autowired
	public void setNawigacja(Nawigacja nawigacja) {
		this.nawigacja = nawigacja;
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
	 * Reakcja na zdarzenie edycji rekordu: zapis przez {@link PokojService#zmien(Pokoj)}
	 * i komunikat z wynikiem. Pokoju, w którym ktoś mieszka, usługa nie zmienia.
	 * Gdy ktoś w międzyczasie zmienił ten pokój, jest komunikat i odświeżenie strony.
	 *
	 * @param event zdarzenie edycji z komponentu p:cellEditor
	 */
	public void onRowEdit(RowEditEvent<Pokoj> event) {
		logg.debug("---> początek onRowEdit dla zdarzenia {}", event);
		WynikZapisu<Pokoj> wynik;
		try {
			wynik = pokojService.zmien(event.getObject());
		} catch (ZajetyNumerException zajety) {
			komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Edycja", zajety.getMessage(), null);
			odswiez();
			return;
		} catch (ConcurrencyFailureException konflikt) {
			zglosKonflikt("Edycja", event.getObject().getId(), konflikt);
			return;
		}
		if (!wynik.udany()) {
			wynik.bledy().forEach(blad -> komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Edycja", blad, null));
			// obiekt w liście ma już błędny wpis z formularza, a w bazie dane są nietknięte
			odswiez();
			return;
		}
		// zapisany rekord ma nową wersję; ze starą następna edycja tego wiersza byłaby konfliktem
		Pokoj zapisany = wynik.obiekt();
		getPokoje().replaceAll(naLiscie -> naLiscie.getId() == zapisany.getId() ? zapisany : naLiscie);
		komunikaty.addMessage("Edycja", "Zapisany " + wynik.obiekt().toString());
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
	 * Nowy rekord. Metoda wywoływana w okienku nowego pokoju: zapis przez
	 * {@link PokojService#dodaj(String, Integer)}. Po zapisie lista wczytuje się na nowo,
	 * więc nowy pokój stoi od razu na swoim miejscu według numeru.
	 * <p>
	 * Przy błędzie w danych, a także gdy ktoś właśnie zajmuje ten sam numer, żądanie jest
	 * oznaczone jako nieudane, więc okienko zostaje otwarte i pokazuje komunikaty.
	 */
	public void onAddNew() {
		logg.debug("-----> dodanie nowego pokoju");
		WynikZapisu<Pokoj> wynik;
		try {
			wynik = pokojService.dodaj(this.numerPokoju, this.liczbaMiejsc);
		} catch (ZajetyNumerException zajety) {
			zglosNieudaneDodanie(List.of(zajety.getMessage()));
			return;
		} catch (ConcurrencyFailureException konflikt) {
			logg.info("-----> Tworzenie: konflikt z cudzą zmianą, {}", konflikt.getClass().getSimpleName());
			zglosNieudaneDodanie(List.of(Messagesy.opisKonfliktu(konflikt)));
			return;
		}
		if (!wynik.udany()) {
			zglosNieudaneDodanie(wynik.bledy());
			return;
		}
		wczytaj();
		komunikaty.addMessage("Tworzenie", "Nowy pokój " + wynik.obiekt().toString());
		anulujNowy();
	}

	/** Pokazuje błędy i zostawia okienko nowego pokoju otwarte, z wpisanymi danymi. */
	private void zglosNieudaneDodanie(List<String> bledy) {
		bledy.forEach(blad -> komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Tworzenie", blad, null));
		komunikaty.oznaczNiepowodzenie();
	}

	/**
	 * Czyści pola okienka nowego pokoju, gdy użytkownik je zamyka bez zapisu.
	 */
	public void anulujNowy() {
		this.numerPokoju = null;
		this.liczbaMiejsc = null;
	}

	/**
	 * Usuwa wybrany pokój przez {@link PokojService#usun(Pokoj)}, z bazy i z listy na ekranie.
	 * Pytanie o potwierdzenie zadaje strona, a metoda wyświetla komunikat z wynikiem.
	 * Pokoju, w którym ktoś mieszka, usługa nie kasuje. Inny błąd kasowania to gruby błąd
	 * i trafia na stronę błędu. Komunikaty i tabelę odświeża atrybut {@code update}
	 * przycisku na stronie.
	 */
	public void deletePokoj() {
		logg.debug("-----> usunięcie pokoju");
		WynikZapisu<Pokoj> wynik;
		try {
			wynik = pokojService.usun(this.wybranyPokoj);
		} catch (ConcurrencyFailureException konflikt) {
			zglosKonflikt("Usunięcie", this.wybranyPokoj.getId(), konflikt);
			return;
		}
		if (!wynik.udany()) {
			wynik.bledy().forEach(blad -> komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, "Usunięcie", blad, null));
			return;
		}
		komunikaty.addMessage("Usunięcie", "Usunięto pokój " + this.wybranyPokoj.getNumerPokoju());
		this.pokoje.remove(this.wybranyPokoj);
		this.wybranyPokoj = null;
	}

	/**
	 * Wczytuje pokoje z bazy na nowo. Strona woła tę metodę
	 * przez {@code <f:viewAction>} przy każdym wejściu na nią, więc po imporcie, kwaterowaniu
	 * czy zmianach na innym ekranie lista nie jest już nieaktualna. Między kliknięciami
	 * na tej samej stronie (AJAX) lista zostaje w widoku, bo przyciski w wierszach tabeli
	 * wskazują rekordy numerem wiersza na tej liście.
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

	/**
	 * Ktoś zmienił albo usunął rekord po wczytaniu listy albo właśnie go zmienia: komunikat
	 * i odświeżenie strony, żeby użytkownik zobaczył aktualne dane i sam zdecydował, co dalej.
	 *
	 * @param tytul tytuł komunikatu
	 * @param id rekord, którego nie udało się zapisać albo usunąć
	 * @param konflikt wyjątek z usługi; do logu idzie tylko jego rodzaj
	 */
	private void zglosKonflikt(String tytul, long id, ConcurrencyFailureException konflikt) {
		logg.info("-----> {}: konflikt z cudzą zmianą, ID {}, {}", tytul, id, konflikt.getClass().getSimpleName());
		komunikaty.addMessage(FacesMessage.SEVERITY_ERROR, tytul, Messagesy.opisKonfliktu(konflikt), null);
		odswiez();
	}

	/** Wczytuje listę i stronę od nowa; komunikaty przechodzą przez przekierowanie. */
	private void odswiez() {
		pokoje = null;
		nawigacja.odswiezStroneOdRazu();
	}
}
