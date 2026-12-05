package org.wojtekz.akademik.entity;

/**
 * Wbrew wszelkim odchyłom płcie są tylko dwie: kobieta i mężczyzna.
 * Enumeracja jest pokrętna, bo w bazie trzymamy napisy "Kobieta" lub "Mezczyzna".
 * 
 * @author Wojtek Zaręba
 *
 */
public enum Plec {
	KOBIETA("Kobieta"),
	MEZCZYZNA("Mezczyzna");
	
	private final String code;

	Plec(String code) {
        this.code = code;
    }

    /**
     * Zamienia napis z bazy na wartość enumeracji.
     *
     * @param code napis z bazy: "Kobieta" albo "Mezczyzna"
     * @return płeć odpowiadająca napisowi
     * @throws IllegalArgumentException gdy napis nie jest żadnym ze znanych kodów
     */
    public static Plec fromCode(String code) {
        if ( "Mezczyzna".equals(code) ) {
            return MEZCZYZNA;
        }
        if ( "Kobieta".equals(code) ) {
            return KOBIETA;
        }
        // zły argument, a nie nieobsługiwana operacja (punkt C5 audytu po Etapie 2)
        throw new IllegalArgumentException("Nieznana płeć: " + code);
    }

    public String getCode() {
        return code;
    }
}
