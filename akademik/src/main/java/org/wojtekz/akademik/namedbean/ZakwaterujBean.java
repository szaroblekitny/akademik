package org.wojtekz.akademik.namedbean;

import java.io.Serializable;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.application.FacesMessage.Severity;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import org.wojtekz.akademik.core.Akademik;
import org.wojtekz.akademik.core.WynikKwaterowania;

/**
 * Bean do obsługi kwaterowania i opróżniania akademika.
 * Robi to metoda {@link org.wojtekz.akademik.core.Akademik#zakwateruj}
 * wywoływana w tym komponencie.
 * 
 * @author Wojciech Zaręba
 *
 */
@Component
// Zakres żądania, a nie sesji (punkt C4 audytu po Etapie 2): bean nie ma stanu, który
// trzeba pamiętać między żądaniami
@Scope("request")
public class ZakwaterujBean implements Serializable {
	private static final long serialVersionUID = 1L;
	private static final Logger logg = LogManager.getLogger();

	private transient Messagesy komunikaty;
	private transient Akademik akademik;
	private transient Nawigacja nawigacja;
	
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
	
	@Autowired
	public void setNawigacja(Nawigacja nawigacja) {
		this.nawigacja = nawigacja;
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
	 *
	 * @return przekierowanie na bieżącą stronę, żeby tabele pokazały nowe przydziały
	 */
	public String zakwateruj() {
		logg.debug("------> zakwateruj w Beanie");
		WynikKwaterowania wynik = akademik.zakwaterujOdNowa();
		Severity poziom = wynik.udane() ? FacesMessage.SEVERITY_INFO : FacesMessage.SEVERITY_ERROR;
		komunikaty.addMessage(poziom, "Kwaterowanie", wynik.komunikat(), null);
		return nawigacja.odswiezStrone();
	}

	/**
	 * Wywołuje metodę {@link org.wojtekz.akademik.core.Akademik#oproznij}
	 * i wyświetla stosowny komunikat.
	 *
	 * @return przekierowanie na bieżącą stronę, żeby tabele pokazały pusty akademik
	 */
	public String oproznij() {
		logg.debug("------> oproznij w Beanie");
		akademik.oproznij();
		komunikaty.addMessage("Opróżnianie", "Akademik opróżniony");
		return nawigacja.odswiezStrone();
	}

}
