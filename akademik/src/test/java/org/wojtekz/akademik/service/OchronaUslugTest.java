package org.wojtekz.akademik.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.wojtekz.akademik.conf.TestConfiguration;
import org.wojtekz.akademik.core.Akademik;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;

/**
 * Użytkownik z rolą PODGLAD nie zmienia danych: każda metoda zmieniająca dane odmawia
 * wyjątkiem {@link AccessDeniedException}, zanim cokolwiek zrobi. Tworzenie plików
 * (eksport) jest dozwolone.
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
@WithMockUser(roles = "PODGLAD")
class OchronaUslugTest {

	@Autowired
	private Akademik akademik;

	@Autowired
	private DaneService daneService;

	@Autowired
	private PokojService pokojService;

	@Autowired
	private StudentService studentService;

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

	@Test
	void testKwaterowania() {
		odmowa(() -> akademik.zakwateruj());
	}

	@Test
	void testKwaterowaniaOdNowa() {
		odmowa(() -> akademik.zakwaterujOdNowa());
	}

	@Test
	void testOproznienia() {
		odmowa(() -> akademik.oproznij());
	}

	@Test
	void testImportu() {
		odmowa(() -> daneService.importuj(new ByteArrayInputStream(new byte[0])));
	}

	@Test
	void testDodaniaPokoju() {
		odmowa(() -> pokojService.dodaj("105", 2));
	}

	@Test
	void testZmianyPokoju() {
		odmowa(() -> pokojService.zmien(new Pokoj()));
	}

	@Test
	void testUsunieciaPokoju() {
		odmowa(() -> pokojService.usun(new Pokoj()));
	}

	@Test
	void testDodaniaStudenta() {
		odmowa(() -> studentService.dodaj("Jan", "Kowal", Plec.MEZCZYZNA));
	}

	@Test
	void testZmianyStudenta() {
		odmowa(() -> studentService.zmien(new Student()));
	}

	@Test
	void testUsunieciaStudenta() {
		odmowa(() -> studentService.usun(new Student()));
	}

	/** Eksport tylko czyta bazę, więc rola PODGLAD może tworzyć plik. */
	@Test
	void testEksportu() {
		Assertions.assertDoesNotThrow(() -> daneService.eksportuj(new ByteArrayOutputStream()));
	}

	/** Sprawdza odmowę i to, że w bazie nic nie przybyło. */
	private void odmowa(Executable dzialanie) {
		Assertions.assertThrows(AccessDeniedException.class, dzialanie);
		Assertions.assertEquals(0, pokojRepo.count());
		Assertions.assertEquals(0, studentRepo.count());
	}
}
