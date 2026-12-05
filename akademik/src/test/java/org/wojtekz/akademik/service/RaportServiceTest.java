package org.wojtekz.akademik.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.core.Akademik;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.raport.PokojRaportu;
import org.wojtekz.akademik.raport.RaportKwaterunku;
import org.wojtekz.akademik.raport.StudentRaportu;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;
import org.xml.sax.SAXException;

/**
 * Testy raportu kwaterunku (krok 2.4 planu naprawczego). Dane przychodzą
 * z importu prawdziwego pliku, a kwaterunek robi prawdziwy {@link Akademik}.
 * XML raportu sprawdzamy schematem {@code /xsd/raport.xsd}.
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
class RaportServiceTest {

	@Autowired
	private RaportService raportService;

	@Autowired
	private DaneService daneService;

	@Autowired
	private Akademik akademik;

	@Autowired
	private PokojRepository pokojRepo;

	@Autowired
	private StudentRepository studentRepo;

	@BeforeEach
	@AfterEach
	void wyczyscBaze() {
		studentRepo.deleteAll();
		pokojRepo.deleteAll();
	}

	/**
	 * Przykład z zasobów (4 pokoje, 7 studentów) po kwaterowaniu: wszyscy mają pokój.
	 * Kolejność: pokoje według numerów, w pokoju studenci według nazwisk.
	 */
	@Test
	void testRaportuPoKwaterowaniu() throws IOException {
		importujPrzyklad();
		akademik.zakwateruj();

		RaportKwaterunku raport = raportService.utworzRaport();

		Assertions.assertEquals(List.of("101", "102", "103", "104"),
				raport.pokoje().stream().map(PokojRaportu::numer).toList());
		// algorytm z kroku 3.2: obie kobiety w pokoju 102 (2 miejsca); mężczyźni w pozostałych,
		// najpierw najmniejsze (101, 103, potem 104 z jednym mieszkańcem)
		PokojRaportu pokoj102 = raport.pokoje().get(1);
		Assertions.assertEquals(List.of(new StudentRaportu("Janina", "Kaptur", Plec.KOBIETA),
				new StudentRaportu("Joanna", "Kowalska", Plec.KOBIETA)), pokoj102.mieszkancy());
		Assertions.assertEquals(0, pokoj102.wolne());
		Assertions.assertEquals(List.of("Kowalski"),
				raport.pokoje().get(0).mieszkancy().stream().map(StudentRaportu::nazwisko).toList());
		Assertions.assertEquals(List.of("Kapucyn", "Kowal", "Kulka"),
				raport.pokoje().get(2).mieszkancy().stream().map(StudentRaportu::nazwisko).toList());
		Assertions.assertEquals(List.of("Kaleta"),
				raport.pokoje().get(3).mieszkancy().stream().map(StudentRaportu::nazwisko).toList());
		Assertions.assertTrue(raport.niezakwaterowani().isEmpty());
		Assertions.assertEquals(4, raport.pokoi());
		Assertions.assertEquals(10, raport.miejsc());
		Assertions.assertEquals(7, raport.studentow());
		Assertions.assertEquals(7, raport.zakwaterowanych());
	}

	/**
	 * Za mało miejsc: jeden pokój na trzech studentów. Ci bez pokoju trafiają do osobnej
	 * listy, w polskiej kolejności nazwisk („Ś” po „S”, a nie na końcu alfabetu).
	 */
	@Test
	void testNiezakwaterowanych() {
		daneService.importuj(strumien("""
				<akademik xmlns="urn:wojtekz:akademik:dane:1">
				  <pokoje>
				    <pokoj numer="1" miejsca="1"/>
				  </pokoje>
				  <studenci>
				    <student plec="MEZCZYZNA"><imie>Adam</imie><nazwisko>Zając</nazwisko></student>
				    <student plec="MEZCZYZNA"><imie>Piotr</imie><nazwisko>Świerk</nazwisko></student>
				    <student plec="MEZCZYZNA"><imie>Jan</imie><nazwisko>Sowa</nazwisko></student>
				  </studenci>
				</akademik>
				"""));
		akademik.zakwateruj();

		RaportKwaterunku raport = raportService.utworzRaport();

		Assertions.assertEquals(List.of("Zając"),
				raport.pokoje().get(0).mieszkancy().stream().map(StudentRaportu::nazwisko).toList());
		Assertions.assertEquals(List.of("Sowa", "Świerk"),
				raport.niezakwaterowani().stream().map(StudentRaportu::nazwisko).toList());
		Assertions.assertEquals(3, raport.studentow());
		Assertions.assertEquals(1, raport.zakwaterowanych());
	}

	/** XML raportu spełnia schemat i zawiera dane z bazy (z polskimi znakami). */
	@Test
	void testZapisuXmlZgodnegoZeSchematem() throws IOException, SAXException {
		importujPrzyklad();
		akademik.zakwateruj();
		ByteArrayOutputStream bajty = new ByteArrayOutputStream();

		RaportKwaterunku raport = raportService.zapiszRaport(bajty);

		sprawdzSchematem(bajty.toByteArray());
		String xml = bajty.toString(StandardCharsets.UTF_8);
		Assertions.assertTrue(xml.contains(RaportService.PRZESTRZEN_NAZW), "Brak przestrzeni nazw:\n" + xml);
		Assertions.assertTrue(xml.contains("<nazwisko>Kaptur</nazwisko>"), xml);
		Assertions.assertTrue(xml.contains("zakwaterowanych=\"7\""), xml);
		Assertions.assertEquals(7, raport.zakwaterowanych());
	}

	/** Pusta baza: poprawny raport z samym podsumowaniem, bez sekcji niezakwaterowanych. */
	@Test
	void testRaportuPustejBazy() throws IOException, SAXException {
		ByteArrayOutputStream bajty = new ByteArrayOutputStream();

		raportService.zapiszRaport(bajty);

		sprawdzSchematem(bajty.toByteArray());
		String xml = bajty.toString(StandardCharsets.UTF_8);
		Assertions.assertTrue(xml.contains("pokoi=\"0\""), xml);
		Assertions.assertFalse(xml.contains("niezakwaterowani"), xml);
	}

	// ===== raport HTML (krok 2.5) =====

	/** Przykład po kwaterowaniu: tabela pokoi, mieszkańcy, zdanie o udanym kwaterunku. */
	@Test
	void testRaportuHtml() throws IOException {
		importujPrzyklad();
		akademik.zakwateruj();
		ByteArrayOutputStream bajty = new ByteArrayOutputStream();

		raportService.zapiszRaportHtml(bajty);

		String html = bajty.toString(StandardCharsets.UTF_8);
		Assertions.assertTrue(html.contains("<table"), "Brak tabeli pokoi:\n" + html);
		Assertions.assertTrue(html.contains("Janina Kaptur"), html);
		Assertions.assertTrue(html.contains("<td>103</td>"), html);
		Assertions.assertTrue(html.contains("Wszyscy studenci są zakwaterowani"), html);
		Assertions.assertFalse(html.contains("Bez pokoju"), "Wszyscy mają pokój, więc bez tej sekcji:\n" + html);
	}

	/** Za mało miejsc: osobna sekcja dla studentów bez pokoju i zdanie z liczbami. */
	@Test
	void testRaportuHtmlNiezakwaterowanych() {
		daneService.importuj(strumien("""
				<akademik xmlns="urn:wojtekz:akademik:dane:1">
				  <pokoje>
				    <pokoj numer="1" miejsca="1"/>
				  </pokoje>
				  <studenci>
				    <student plec="MEZCZYZNA"><imie>Adam</imie><nazwisko>Zając</nazwisko></student>
				    <student plec="MEZCZYZNA"><imie>Piotr</imie><nazwisko>Świerk</nazwisko></student>
				  </studenci>
				</akademik>
				"""));
		akademik.zakwateruj();
		ByteArrayOutputStream bajty = new ByteArrayOutputStream();

		raportService.zapiszRaportHtml(bajty);

		String html = bajty.toString(StandardCharsets.UTF_8);
		Assertions.assertTrue(html.contains("Bez pokoju"), html);
		Assertions.assertTrue(html.contains("Piotr Świerk"), html);
		Assertions.assertTrue(html.contains("Zakwaterowano 1 z 2 studentów"), html);
	}

	/**
	 * Dane z bazy nie mogą stać się kodem HTML: nazwisko {@code <b>Zły</b>} ma się
	 * pojawić jako tekst ({@code &lt;b&gt;}), a nie jako pogrubienie. To ochrona przed
	 * atakiem XSS (Cross-Site Scripting), gdyby ktoś zamiast {@code <b>} wpisał {@code <script>}.
	 */
	@Test
	void testZnakowSpecjalnychWHtml() {
		daneService.importuj(strumien("""
				<akademik xmlns="urn:wojtekz:akademik:dane:1">
				  <studenci>
				    <student plec="KOBIETA"><imie>Ola</imie><nazwisko>&lt;b&gt;Zły&lt;/b&gt;</nazwisko></student>
				  </studenci>
				</akademik>
				"""));
		ByteArrayOutputStream bajty = new ByteArrayOutputStream();

		raportService.zapiszRaportHtml(bajty);

		String html = bajty.toString(StandardCharsets.UTF_8);
		Assertions.assertTrue(html.contains("Ola &lt;b&gt;Zły&lt;/b&gt;"), html);
		Assertions.assertFalse(html.contains("<b>Zły"), html);
	}

	/**
	 * Student bez płci: raport nie spełniłby schematu (płeć jest wymagana), więc usługa
	 * zgłasza wyjątek z komunikatem dla użytkownika, a nie {@code NullPointerException}.
	 */
	@Test
	void testRaportuZeStudentemBezPlci() {
		zapiszStudentaBezPlci();

		NiekompletneDaneException blad = Assertions.assertThrows(NiekompletneDaneException.class,
				() -> raportService.zapiszRaport(new ByteArrayOutputStream()));

		Assertions.assertTrue(blad.getMessage().contains("Gerwazy Kapuściński"),
				"Komunikat powinien wskazać studenta, jest: " + blad.getMessage());
	}

	// ----- pomocnicze -----

	/** Student bez płci, jak Gerwazy z błędu zgłoszonego 11.11.2026. */
	private Student zapiszStudentaBezPlci() {
		Student gerwazy = new Student();
		gerwazy.setId(1);
		gerwazy.setImie("Gerwazy");
		gerwazy.setNazwisko("Kapuściński");
		gerwazy.setPlec(null);
		return studentRepo.save(gerwazy);
	}

	private void importujPrzyklad() throws IOException {
		try (InputStream plik = getClass().getResourceAsStream("/dane/przyklad.xml")) {
			Assertions.assertNotNull(plik, "Brak pliku /dane/przyklad.xml w zasobach testowych");
			daneService.importuj(plik);
		}
	}

	private static InputStream strumien(String xml) {
		return new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
	}

	/** Rzuca wyjątek z opisem, jeśli XML nie spełnia {@code raport.xsd}. */
	private static void sprawdzSchematem(byte[] xml) throws IOException, SAXException {
		Schema schemat = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI)
				.newSchema(RaportServiceTest.class.getResource("/xsd/raport.xsd"));
		schemat.newValidator().validate(new StreamSource(new ByteArrayInputStream(xml)));
	}
}
