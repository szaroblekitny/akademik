package org.wojtekz.akademik.namedbean;

import static org.mockito.Mockito.mock;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.primefaces.model.StreamedContent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.raport.PokojRaportu;
import org.wojtekz.akademik.raport.RaportKwaterunku;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;
import org.wojtekz.akademik.service.RaportService;

/**
 * Test beana raportu: plik XML do pobrania ma właściwą nazwę, typ i treść, a strona
 * raportu dostaje raport z bazy i zdanie podsumowania. Sam raport sprawdza
 * {@code RaportServiceTest}.
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
@WebAppConfiguration
class RaportBeanTest {

	@Autowired
	private RaportBean raportBean;

	@Autowired
	private PokojRepository pokojRepo;

	@Autowired
	private StudentRepository studentRepo;

	@AfterEach
	void wyczyscBaze() {
		studentRepo.deleteAll();
		pokojRepo.deleteAll();
	}

	@Test
	void testRaportuDoPobrania() throws IOException {
		Pokoj pokoj = new Pokoj();
		pokoj.setNumerPokoju("101");
		pokoj.setLiczbaMiejsc(2);
		pokojRepo.save(pokoj);

		StreamedContent plik = raportBean.getRaportXml();

		Assertions.assertNotNull(plik, "Bean powinien dać plik do pobrania");
		Assertions.assertEquals("raport-kwaterunku.xml", plik.getName());
		Assertions.assertEquals("application/xml", plik.getContentType());
		try (InputStream in = plik.getStream().get()) {
			String xml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
			Assertions.assertTrue(xml.contains("numer=\"101\""), xml);
		}
	}

	/**
	 * Gruby błąd usługi raportu (udawana mockiem awaria bazy) ma wyjść
	 * z beana, żeby JSF przeniósł użytkownika na stronę błędu {@code errors.xhtml}.
	 */
	@Test
	void testGrubegoBleduRaportu() {
		RaportService awaria = mock(RaportService.class);
		when(awaria.zapiszRaport(any())).thenThrow(new IllegalStateException("awaria bazy"));
		raportBean.setRaportService(awaria);

		Assertions.assertThrows(IllegalStateException.class, () -> raportBean.getRaportXml());
	}

	// ===== strona raportu =====

	/** {@code wczytaj()} tworzy raport z aktualnego stanu bazy. */
	@Test
	void testWczytaniaRaportu() {
		pokojRepo.save(pokoj("101", 2));

		raportBean.wczytaj();

		RaportKwaterunku raport = raportBean.getRaport();
		Assertions.assertNotNull(raport, "Po wczytaniu bean powinien mieć raport");
		Assertions.assertEquals(List.of("101"), raport.pokoje().stream().map(PokojRaportu::numer).toList());
	}

	@Test
	void testPodsumowaniaBezStudentow() {
		pokojRepo.save(pokoj("101", 2));

		raportBean.wczytaj();

		Assertions.assertEquals("W bazie nie ma studentów.", raportBean.getPodsumowanie());
	}

	@Test
	void testPodsumowaniaWszystkichZakwaterowanych() {
		Pokoj pokoj = pokojRepo.save(pokoj("101", 2));
		studentRepo.save(student("Anna", "Nowak", Plec.KOBIETA, pokoj));

		raportBean.wczytaj();

		Assertions.assertEquals("Wszyscy studenci są zakwaterowani (1).", raportBean.getPodsumowanie());
	}

	@Test
	void testPodsumowaniaCzesciStudentow() {
		Pokoj pokoj = pokojRepo.save(pokoj("101", 1));
		studentRepo.save(student("Anna", "Nowak", Plec.KOBIETA, pokoj));
		studentRepo.save(student("Piotr", "Świerk", Plec.MEZCZYZNA, null));

		raportBean.wczytaj();

		Assertions.assertEquals("Zakwaterowano 1 z 2 studentów.", raportBean.getPodsumowanie());
	}

	// ----- pomocnicze -----

	private static Pokoj pokoj(String numer, int miejsca) {
		Pokoj pokoj = new Pokoj();
		pokoj.setNumerPokoju(numer);
		pokoj.setLiczbaMiejsc(miejsca);
		return pokoj;
	}

	private static Student student(String imie, String nazwisko, Plec plec, Pokoj pokoj) {
		Student student = new Student();
		student.setImie(imie);
		student.setNazwisko(nazwisko);
		student.setPlec(plec);
		student.setPokoj(pokoj);
		return student;
	}
}
