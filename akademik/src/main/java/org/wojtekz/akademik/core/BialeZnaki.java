package org.wojtekz.akademik.core;

import jakarta.xml.bind.annotation.adapters.CollapsedStringAdapter;

/**
 * Porządkowanie białych znaków w tekstach z formularzy: numerze pokoju, imieniu i nazwisku.
 * <p>
 * Reguła jest taka sama jak w typie {@code xs:token}, którego schemat
 * {@code xsd/akademik.xsd} używa dla tych samych danych w pliku. Schemat najpierw zwija białe
 * znaki, a dopiero potem sprawdza długość i to, czy numery pokoi się nie powtarzają. Gdyby
 * formularz liczył je inaczej, dałoby się dodać pokoje „1 A” i „1  A” (z dwiema spacjami),
 * które dla schematu mają ten sam numer, i eksport by się nie udał.
 * <p>
 * Przy wczytywaniu pliku tę samą regułę stosuje JAXB: pola klas {@code PokojXml}
 * i {@code StudentXml} mają adapter {@link CollapsedStringAdapter}, z którego korzysta
 * też ta klasa.
 *
 * @author Wojciech Zaręba
 */
public final class BialeZnaki {
	private static final CollapsedStringAdapter REGULA_XS_TOKEN = new CollapsedStringAdapter();

	private BialeZnaki() {
	}

	/**
	 * Usuwa białe znaki z początku i końca tekstu, a każdy ich ciąg w środku zamienia na jedną
	 * spację. Białe znaki to tutaj spacja, tabulator, powrót karetki i nowy wiersz; twarda
	 * spacja (U+00A0) się do nich nie zalicza, tak samo jak w schemacie.
	 *
	 * @param napis tekst z formularza
	 * @return tekst zwinięty; z samych białych znaków powstaje pusty napis,
	 *         a {@code null} zostaje {@code null}
	 */
	public static String zwin(String napis) {
		return REGULA_XS_TOKEN.unmarshal(napis);
	}
}
