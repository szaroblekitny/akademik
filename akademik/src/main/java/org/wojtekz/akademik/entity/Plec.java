package org.wojtekz.akademik.entity;

/**
 * Wbrew wszelkim odchyłom płcie są tylko dwie: kobieta i mężczyzna.
 * <p>
 * W bazie płeć zapisuje się jednoliterowym kodem: {@code K} albo {@code M}
 * (zamianę robi {@link KonwerterPlci}). Pliki XML i raporty używają nazw stałych
 * ({@code KOBIETA}, {@code MEZCZYZNA}), a nie kodów.
 *
 * @author Wojtek Zaręba
 *
 */
public enum Plec {
	KOBIETA("K"),
	MEZCZYZNA("M");

	private final String code;

	Plec(String code) {
		this.code = code;
	}

	/**
	 * Zamienia kod z bazy na wartość enumeracji.
	 *
	 * @param code kod z bazy: "K" albo "M"
	 * @return płeć odpowiadająca kodowi
	 * @throws IllegalArgumentException gdy napis nie jest żadnym ze znanych kodów
	 */
	public static Plec fromCode(String code) {
		for (Plec plec : values()) {
			if (plec.code.equals(code)) {
				return plec;
			}
		}
		throw new IllegalArgumentException("Nieznana płeć: " + code);
	}

	/**
	 * @return jednoliterowy kod płci zapisywany w bazie
	 */
	public String getCode() {
		return code;
	}
}
