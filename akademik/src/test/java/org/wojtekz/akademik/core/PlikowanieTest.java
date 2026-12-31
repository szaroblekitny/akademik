package org.wojtekz.akademik.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.plik.DaneZPliku;
import org.wojtekz.akademik.plik.NieprawidlowyPlikException;

/**
 * Testy zapisu i odczytu plików z danymi przez JAXB (krok 2.1a planu naprawczego).
 * Format opisuje schemat {@code src/main/resources/xsd/akademik.xsd}.
 * <p>
 * Do części 1 kroku 2.1a nazywała się {@code PlikowanieJaxbTest}, a obok był stary
 * {@code PlikowanieTest} dla XStreama. W części 2 stary test zniknął razem z XStreamem.
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
class PlikowanieTest {

	/** Treść pliku, którego import nie może odczytać; schemat przyjąłby ją jako imię. */
	private static final String TRESC_PLIKU_SERWERA = "TajnaTresc";

	@Autowired
	private Plikowanie plikowanie;

	/** Przykład z {@code src/test/resources/dane}: 4 pokoje i 7 studentów. */
	@Test
	void testWczytaniaPrzykladu() throws IOException {
		DaneZPliku dane;
		try (InputStream plik = getClass().getResourceAsStream("/dane/przyklad.xml")) {
			Assertions.assertNotNull(plik, "Brak pliku /dane/przyklad.xml w zasobach testowych");
			dane = plikowanie.wczytajDane(plik);
		}

		Assertions.assertEquals(4, dane.pokoje().size());
		Assertions.assertEquals(7, dane.studenci().size());

		Pokoj trzeci = dane.pokoje().get(2);
		Assertions.assertEquals("103", trzeci.getNumerPokoju());
		Assertions.assertEquals(3, trzeci.getLiczbaMiejsc());
		Assertions.assertEquals(0, trzeci.getId(), "Plik nie ma ID, więc encja nie powinna go mieć");

		Student drugi = dane.studenci().get(1);
		Assertions.assertEquals("Joanna", drugi.getImie());
		Assertions.assertEquals("Kowalska", drugi.getNazwisko());
		Assertions.assertEquals(Plec.KOBIETA, drugi.getPlec());
		Assertions.assertNull(drugi.getPokoj());

		Student piaty = dane.studenci().get(4);
		Assertions.assertEquals("Jeremi", piaty.getImie());
		Assertions.assertEquals("Kulka", piaty.getNazwisko());
		Assertions.assertEquals(Plec.MEZCZYZNA, piaty.getPlec());
		Assertions.assertNull(piaty.getPokoj());
	}

	/** Eksport i ponowny import dają te same dane, a zapisany plik spełnia schemat. */
	@Test
	void testZapisuIOdczytu() {
		List<Pokoj> pokoje = List.of(pokoj(7, "101", 2), pokoj(8, "103A", 4));
		List<Student> studenci = List.of(student(5, "Łucja", "Żółć", Plec.KOBIETA));

		ByteArrayOutputStream bajty = new ByteArrayOutputStream();
		plikowanie.zapiszDane(bajty, pokoje, studenci);
		String xml = bajty.toString(StandardCharsets.UTF_8);

		Assertions.assertTrue(xml.contains("urn:wojtekz:akademik:dane:1"), "Brak przestrzeni nazw:\n" + xml);
		Assertions.assertFalse(xml.contains("id="), "Plik nie powinien zawierać ID:\n" + xml);

		// wczytajDane sprawdza schemat, więc przejście tej linii oznacza też zgodność ze schematem
		DaneZPliku dane = plikowanie.wczytajDane(new ByteArrayInputStream(bajty.toByteArray()));

		Assertions.assertEquals(List.of("101", "103A"),
				dane.pokoje().stream().map(Pokoj::getNumerPokoju).toList());
		Assertions.assertEquals(List.of(2, 4),
				dane.pokoje().stream().map(Pokoj::getLiczbaMiejsc).toList());
		Student lucja = dane.studenci().get(0);
		Assertions.assertEquals("Łucja", lucja.getImie(), "Polskie znaki muszą przetrwać zapis i odczyt");
		Assertions.assertEquals("Żółć", lucja.getNazwisko());
		Assertions.assertEquals(Plec.KOBIETA, lucja.getPlec());
	}

	/**
	 * Schemat zwija białe znaki, zanim sprawdzi długość, więc przyjmuje taki plik. Encje mają
	 * dostać teksty zwinięte tak samo, a nie surowe, z wcięciami z pliku.
	 */
	@Test
	void testBialychZnakow() {
		String xml = """
				<akademik xmlns="urn:wojtekz:akademik:dane:1">
				  <pokoje>
				    <pokoj numer="  101  " miejsca="1"/>
				    <pokoj numer="1   A" miejsca="2"/>
				  </pokoje>
				  <studenci>
				    <student plec="KOBIETA">
				      <imie>
				        Anna
				        Maria
				      </imie>
				      <nazwisko> Nowak </nazwisko>
				    </student>
				  </studenci>
				</akademik>
				""";

		DaneZPliku dane = plikowanie.wczytajDane(strumien(xml));

		Assertions.assertEquals(List.of("101", "1 A"),
				dane.pokoje().stream().map(Pokoj::getNumerPokoju).toList());
		Assertions.assertEquals("Anna Maria", dane.studenci().get(0).getImie());
		Assertions.assertEquals("Nowak", dane.studenci().get(0).getNazwisko());
	}

	/** Plik niezgodny ze schematem: dwa pokoje o tym samym numerze. */
	@Test
	void testOdrzuceniaPlikuNiezgodnegoZeSchematem() {
		String xml = """
				<akademik xmlns="urn:wojtekz:akademik:dane:1">
				  <pokoje>
				    <pokoj numer="101" miejsca="1"/>
				    <pokoj numer="101" miejsca="2"/>
				  </pokoje>
				</akademik>
				""";

		NieprawidlowyPlikException blad = Assertions.assertThrows(NieprawidlowyPlikException.class,
				() -> plikowanie.wczytajDane(strumien(xml)));

		Assertions.assertTrue(blad.getMessage().contains("101"),
				"Komunikat powinien wskazać powtórzony numer, jest: " + blad.getMessage());
	}

	/**
	 * Ochrona przed atakiem XXE (XML External Entity): plik deklaruje „encję zewnętrzną”,
	 * która miałaby wczytać do danych zawartość pliku z dysku serwera.
	 * <p>
	 * Plik na dysku istnieje, a jego treść jest poprawnym imieniem, więc bez ochrony import by się
	 * udał. Tekst „Ala” przed encją pilnuje przypadku, gdy parser zna encję, ale wstawia w jej
	 * miejsce pusty tekst: samo puste imię odrzuciłby schemat i test nie zauważyłby braku ochrony.
	 */
	@Test
	void testOdrzuceniaEncjiZewnetrznej(@TempDir Path katalog) throws IOException {
		Path plikSerwera = Files.writeString(katalog.resolve("plik.txt"), TRESC_PLIKU_SERWERA);

		sprawdzOdrzucenieEncji("<!DOCTYPE akademik [ <!ENTITY sekret SYSTEM \"" + plikSerwera.toUri() + "\"> ]>");
	}

	/**
	 * Encja może być też zdefiniowana w osobnym pliku DTD (Document Type Definition), do którego
	 * dokument tylko się odwołuje. Parser ma po ten plik nie sięgać. Samo wyłączenie encji
	 * zewnętrznych tego nie blokuje, robi to dopiero wyłączenie DTD.
	 */
	@Test
	void testOdrzuceniaZewnetrznegoDtd(@TempDir Path katalog) throws IOException {
		Path plikDtd = Files.writeString(katalog.resolve("encje.dtd"),
				"<!ENTITY sekret \"" + TRESC_PLIKU_SERWERA + "\">");

		sprawdzOdrzucenieEncji("<!DOCTYPE akademik SYSTEM \"" + plikDtd.toUri() + "\">");
	}

	/**
	 * Krok 2.6: użytkownik wybrał zamiast pliku danych np. zdjęcie. Tu: początek
	 * pliku JPEG (bajty FF D8 FF E0, potem "JFIF"). Ma być czytelny wyjątek, a nie
	 * błąd parsera z głębi biblioteki.
	 */
	@Test
	void testOdrzuceniaPlikuNieXml() {
		byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0};

		NieprawidlowyPlikException blad = Assertions.assertThrows(NieprawidlowyPlikException.class,
				() -> plikowanie.wczytajDane(new ByteArrayInputStream(jpeg)));

		Assertions.assertTrue(blad.getMessage().startsWith("Nieprawidłowy plik z danymi"), blad.getMessage());
	}

	/**
	 * Krok 2.6: plik w starym formacie XStream sprzed kroku 2.1a (korzeń {@code <list>},
	 * pełne nazwy klas, pole {@code id}). Taki plik mógł zostać z dawnych wersji
	 * aplikacji; import ma go odrzucić z komunikatem, w którym widać zły korzeń.
	 */
	@Test
	void testOdrzuceniaStaregoFormatuXStream() {
		String xml = """
				<list>
				  <org.wojtekz.akademik.entity.Pokoj>
				    <id>1</id>
				    <numerPokoju>101</numerPokoju>
				    <liczbaMiejsc>2</liczbaMiejsc>
				  </org.wojtekz.akademik.entity.Pokoj>
				</list>
				""";

		NieprawidlowyPlikException blad = Assertions.assertThrows(NieprawidlowyPlikException.class,
				() -> plikowanie.wczytajDane(strumien(xml)));

		Assertions.assertTrue(blad.getMessage().contains("list"),
				"Komunikat powinien wskazać nieznany korzeń, jest: " + blad.getMessage());
	}

	// ----- pomocnicze -----

	/**
	 * Wczytuje dane studenta z encją {@code sekret} w imieniu i sprawdza, że plik jest odrzucony
	 * z powodu tej encji, a treść pliku z serwera nie wycieka w komunikacie.
	 *
	 * @param doctype deklaracja {@code <!DOCTYPE ...>}, która definiuje encję
	 */
	private void sprawdzOdrzucenieEncji(String doctype) {
		String xml = """
				<?xml version="1.0" encoding="UTF-8"?>
				%s
				<akademik xmlns="urn:wojtekz:akademik:dane:1">
				  <studenci>
				    <student plec="KOBIETA"><imie>Ala &sekret;</imie><nazwisko>Nowak</nazwisko></student>
				  </studenci>
				</akademik>
				""".formatted(doctype);

		NieprawidlowyPlikException blad = Assertions.assertThrows(NieprawidlowyPlikException.class,
				() -> plikowanie.wczytajDane(strumien(xml)));

		Assertions.assertTrue(blad.getMessage().contains("\"sekret\""),
				"Komunikat powinien wskazać encję, jest: " + blad.getMessage());
		Assertions.assertFalse(blad.getMessage().contains(TRESC_PLIKU_SERWERA),
				"Treść pliku z serwera w komunikacie: " + blad.getMessage());
	}

	private static InputStream strumien(String xml) {
		return new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
	}

	private static Pokoj pokoj(long id, String numer, int miejsc) {
		Pokoj pokoj = new Pokoj();
		pokoj.setId(id);
		pokoj.setNumerPokoju(numer);
		pokoj.setLiczbaMiejsc(miejsc);
		return pokoj;
	}

	private static Student student(long id, String imie, String nazwisko, Plec plec) {
		Student student = new Student();
		student.setId(id);
		student.setImie(imie);
		student.setNazwisko(nazwisko);
		student.setPlec(plec);
		return student;
	}
}
