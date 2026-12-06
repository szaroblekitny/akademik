package org.wojtekz.akademik.core;

/**
 * Wynik kwaterowania z {@link Akademik#zakwateruj()}: czy wszyscy dostali pokój, ilu nie
 * dostało i meldunek dla użytkownika. Kod decyduje na podstawie {@link #udane()}
 * i {@link #niezakwaterowani()}; {@link #komunikat()} służy tylko do wyświetlenia.
 *
 * @param udane {@code true}, gdy każdy student dostał pokój
 * @param niezakwaterowani liczba studentów, dla których zabrakło miejsca
 * @param komunikat meldunek dla użytkownika
 */
public record WynikKwaterowania(boolean udane, int niezakwaterowani, String komunikat) {
}
