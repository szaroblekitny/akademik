package org.wojtekz.akademik.namedbean;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import org.wojtekz.akademik.raport.RaportKwaterunku;
import org.wojtekz.akademik.service.RaportService;

/**
 * Bean JSF do raportu kwaterunku: daje stronie {@code raport.xhtml} raport z aktualnym
 * stanem akademika i zdanie podsumowania, a pozycji menu „Raport XML” plik
 * {@code raport-kwaterunku.xml} do pobrania.
 * <p>
 * Zakres żądania: raport ma być świeży przy każdym wejściu na stronę, więc nie ma
 * powodu trzymać go w sesji.
 * <p>
 * Błąd przy tworzeniu raportu (np. brak połączenia z bazą) wychodzi z beana
 * i JSF przenosi użytkownika na stronę błędu {@code errors.xhtml}.
 *
 * @author Wojciech Zaręba
 */
@Component
@Scope("request")
public class RaportBean {
	private static final Logger logg = LogManager.getLogger();

	/** Nazwa pliku, którą przeglądarka zaproponuje przy zapisie. */
	static final String NAZWA_PLIKU = "raport-kwaterunku.xml";

	private RaportService raportService;

	/** Raport dla strony, wczytany przez {@link #wczytaj()}. */
	private RaportKwaterunku raport;

	@Autowired
	public void setRaportService(RaportService raportService) {
		this.raportService = raportService;
	}

	/**
	 * Tworzy raport z aktualnego stanu bazy dla strony {@code raport.xhtml}. Woła ją
	 * {@code <f:viewAction>} przy każdym wejściu na stronę.
	 */
	public void wczytaj() {
		raport = raportService.utworzRaport();
	}

	/**
	 * @return raport wczytany przez {@link #wczytaj()}
	 */
	public RaportKwaterunku getRaport() {
		return raport;
	}

	/**
	 * Jedno zdanie o wyniku kwaterunku. Liczby pochodzą z raportu, który liczy je z list
	 * pokoi i studentów.
	 *
	 * @return zdanie podsumowania raportu, np. „Zakwaterowano 3 z 7 studentów.”
	 */
	public String getPodsumowanie() {
		int studentow = raport.studentow();
		int zakwaterowanych = raport.zakwaterowanych();
		if (studentow == 0) {
			return "W bazie nie ma studentów.";
		}
		if (zakwaterowanych == studentow) {
			return "Wszyscy studenci są zakwaterowani (" + studentow + ").";
		}
		return "Zakwaterowano " + zakwaterowanych + " z " + studentow + " studentów.";
	}

	/**
	 * Tworzy raport XML z aktualnych danych. {@code <p:fileDownload>} woła tę metodę
	 * przy każdym kliknięciu pozycji menu i wysyła wynik do przeglądarki.
	 *
	 * @return zawartość pliku, nazwa i typ
	 */
	public StreamedContent getRaportXml() {
		ByteArrayOutputStream bajty = new ByteArrayOutputStream();
		// wyjątków celowo nie łapiemy: błąd ma trafić na stronę błędu
		raportService.zapiszRaport(bajty);
		byte[] zawartosc = bajty.toByteArray();
		logg.debug("-------> RaportBean: {}, {} bajtów", NAZWA_PLIKU, zawartosc.length);

		return DefaultStreamedContent.builder()
				.name(NAZWA_PLIKU)
				.contentType("application/xml")
				.contentLength((long) zawartosc.length)
				.stream(() -> new ByteArrayInputStream(zawartosc))
				.build();
	}
}
