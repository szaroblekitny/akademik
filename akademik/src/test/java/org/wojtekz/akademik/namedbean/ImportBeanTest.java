package org.wojtekz.akademik.namedbean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import jakarta.faces.application.FacesMessage;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.primefaces.model.file.UploadedFile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;
import org.wojtekz.akademik.service.DaneService;

/**
 * Test beana importu (krok 2.3 planu naprawczego). Przesłany plik udaje mock
 * {@link UploadedFile} z Mockito, a komunikaty JSF mock {@link Messagesy}, bo w teście
 * nie ma {@code FacesContext}. Usługa i baza HSQLDB są prawdziwe.
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
// metody zmieniające dane wolno wołać tylko kierownikowi
@WithMockUser(roles = "KIEROWNIK")
@WebAppConfiguration
class ImportBeanTest {

	@Autowired
	private ImportBean importBean;

	@Autowired
	private PokojRepository pokojRepo;

	@Autowired
	private StudentRepository studentRepo;

	private Messagesy komunikaty;

	/** Po imporcie strona wczytuje się od nowa, także po błędzie, żeby pokazać komunikat. */
	private static final String ODSWIEZENIE = "/pokoj.xhtml?faces-redirect=true";

	@BeforeEach
	void przygotuj() {
		wyczyscBaze();
		komunikaty = mock(Messagesy.class);
		importBean.setMessagesy(komunikaty);
		Nawigacja nawigacja = mock(Nawigacja.class);
		when(nawigacja.odswiezStrone()).thenReturn(ODSWIEZENIE);
		importBean.setNawigacja(nawigacja);
		// stary pokój, który import ma skasować
		Pokoj stary = new Pokoj();
		stary.setNumerPokoju("STARY");
		stary.setLiczbaMiejsc(1);
		pokojRepo.save(stary);
	}

	@AfterEach
	void wyczyscBaze() {
		studentRepo.deleteAll();
		pokojRepo.deleteAll();
	}

	/** Przykład z zasobów testowych zastępuje dane w bazie, a ekran dostaje wynik. */
	@Test
	void testImportuPliku() throws IOException {
		try (InputStream przyklad = getClass().getResourceAsStream("/dane/przyklad.xml")) {
			Assertions.assertNotNull(przyklad, "Brak pliku /dane/przyklad.xml w zasobach testowych");
			importBean.setFile(plik("przyklad.xml", przyklad.readAllBytes()));
		}

		Assertions.assertEquals(ODSWIEZENIE, importBean.upload());

		Assertions.assertEquals(4, pokojRepo.count(), "Powinny być tylko 4 pokoje z pliku");
		Assertions.assertTrue(pokojRepo.findByNumerPokoju("STARY").isEmpty(), "Stary pokój powinien zniknąć");
		Assertions.assertEquals(7, studentRepo.count());
		verify(komunikaty).addMessage(ImportBean.IMPORT_PLIKU, "Plik przyklad.xml: wczytano pokoi 4, studentów 7");
	}

	/** Błędny plik: komunikat o błędzie, a stare dane zostają. */
	@Test
	void testImportuBlednegoPliku() throws IOException {
		String xml = """
				<akademik xmlns="urn:wojtekz:akademik:dane:1">
				  <pokoje>
				    <pokoj numer="101" miejsca="0"/>
				  </pokoje>
				</akademik>
				""";
		importBean.setFile(plik("zly.xml", xml.getBytes(StandardCharsets.UTF_8)));

		Assertions.assertEquals(ODSWIEZENIE, importBean.upload());

		verify(komunikaty).addMessage(eq(FacesMessage.SEVERITY_ERROR), eq(ImportBean.IMPORT_PLIKU),
				contains("Nieprawidłowy plik"), isNull());
		Assertions.assertEquals(1, pokojRepo.count(), "Stary pokój powinien zostać");
		Assertions.assertFalse(pokojRepo.findByNumerPokoju("STARY").isEmpty());
	}

	@Test
	void testBrakuPliku() {
		importBean.setFile(null);

		Assertions.assertEquals(ODSWIEZENIE, importBean.upload());

		verify(komunikaty).addMessage(ImportBean.IMPORT_PLIKU, "Brak pliku");
		Assertions.assertEquals(1, pokojRepo.count());
	}

	/**
	 * Krok 2.6: przesłanego pliku nie da się odczytać (np. przerwane połączenie).
	 * To gruby błąd, a nie błąd w danych, więc wychodzi z beana (JSF pokaże stronę
	 * błędu). {@code IOException} jest kontrolowany, więc bean opakowuje go
	 * w niekontrolowany {@link UncheckedIOException}. Stare dane zostają.
	 */
	@Test
	void testBleduOdczytuPliku() throws IOException {
		UploadedFile plik = mock(UploadedFile.class);
		when(plik.getFileName()).thenReturn("przerwany.xml");
		when(plik.getSize()).thenReturn(100L);
		when(plik.getInputStream()).thenThrow(new IOException("połączenie przerwane"));
		importBean.setFile(plik);

		Assertions.assertThrows(UncheckedIOException.class, () -> importBean.upload());

		verifyNoInteractions(komunikaty);
		Assertions.assertEquals(1, pokojRepo.count(), "Stary pokój powinien zostać");
	}

	/** Ktoś trzyma blokadę na danych, które import ma skasować: komunikat zamiast strony błędu. */
	@Test
	void testImportuPrzyCudzejBlokadzie() throws IOException {
		DaneService zablokowana = mock(DaneService.class);
		when(zablokowana.importuj(any())).thenThrow(new CannotAcquireLockException("blokada testowa"));
		importBean.setDaneService(zablokowana);
		importBean.setFile(plik("dane.xml", new byte[] {1}));

		String przejscie = Assertions.assertDoesNotThrow(() -> importBean.upload());

		Assertions.assertEquals(ODSWIEZENIE, przejscie);
		verify(komunikaty).addMessage(FacesMessage.SEVERITY_ERROR, ImportBean.IMPORT_PLIKU,
				"Plik nie został wczytany. Ktoś właśnie zmienia te dane. Spróbuj ponownie za chwilę.", null);
	}

	// ----- pomocnicze -----

	/** Udawany plik przesłany przez {@code <p:fileUpload>}. */
	private static UploadedFile plik(String nazwa, byte[] zawartosc) throws IOException {
		UploadedFile plik = mock(UploadedFile.class);
		when(plik.getFileName()).thenReturn(nazwa);
		when(plik.getSize()).thenReturn((long) zawartosc.length);
		when(plik.getInputStream()).thenReturn(new ByteArrayInputStream(zawartosc));
		return plik;
	}
}
