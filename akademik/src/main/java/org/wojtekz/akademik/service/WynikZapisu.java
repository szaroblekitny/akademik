package org.wojtekz.akademik.service;

import java.util.List;

/**
 * Wynik dodania, zmiany albo usunięcia rekordu przez usługę.
 * <p>
 * Błędy w danych (np. zajęty numer pokoju) to zwykły wynik, a nie wyjątek: bean pokazuje
 * je użytkownikowi jako komunikaty. Wyjątek oznacza gruby błąd i kończy się stroną błędu.
 *
 * @param <T> typ rekordu, np. {@code Pokoj}
 * @param obiekt rekord po zapisie (z ID nadanym przez bazę) albo rekord, którego nie zapisano
 * @param bledy komunikaty dla użytkownika; pusta lista, gdy operacja się udała
 * @author Wojciech Zaręba
 */
public record WynikZapisu<T>(T obiekt, List<String> bledy) {

	/**
	 * Kopiuje listę błędów, żeby wynik był niezmienny.
	 */
	public WynikZapisu {
		bledy = List.copyOf(bledy);
	}

	/**
	 * @param <T> typ rekordu
	 * @param obiekt zapisany albo usunięty rekord
	 * @return wynik udanej operacji
	 */
	public static <T> WynikZapisu<T> udany(T obiekt) {
		return new WynikZapisu<>(obiekt, List.of());
	}

	/**
	 * @return {@code true}, gdy operacja się udała, czyli nie ma błędów
	 */
	public boolean udany() {
		return bledy.isEmpty();
	}
}
