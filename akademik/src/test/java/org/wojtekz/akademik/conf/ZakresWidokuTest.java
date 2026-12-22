package org.wojtekz.akademik.conf;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy zakresu widoku. Mapę widoku, którą w aplikacji daje JSF, zastępuje zwykła mapa:
 * podmiana mapy to przejście do innego widoku.
 *
 * @author Wojciech Zaręba
 */
class ZakresWidokuTest {

	private static final String BEAN = "studentBean";

	private Map<String, Object> mapaWidoku = new HashMap<>();
	private final ZakresWidoku zakres = new ZakresWidoku(() -> mapaWidoku);

	/** Między kliknięciami na tej samej stronie bean jest ten sam. */
	@Test
	void testTegoSamegoWidoku() {
		Object pierwszy = zakres.get(BEAN, Object::new);

		Assertions.assertSame(pierwszy, zakres.get(BEAN, Object::new));
	}

	/** Inna karta ma swój bean, a powrót do pierwszej daje jej dawny egzemplarz. */
	@Test
	void testDwochWidokow() {
		Map<String, Object> pierwszyWidok = mapaWidoku;
		Object pierwszy = zakres.get(BEAN, Object::new);

		mapaWidoku = new HashMap<>();
		Assertions.assertNotSame(pierwszy, zakres.get(BEAN, Object::new));

		mapaWidoku = pierwszyWidok;
		Assertions.assertSame(pierwszy, zakres.get(BEAN, Object::new));
	}

	/** Usunięty bean wraca do wołającego, a następne pobranie tworzy nowy. */
	@Test
	void testUsuniecia() {
		Object pierwszy = zakres.get(BEAN, Object::new);

		Assertions.assertSame(pierwszy, zakres.remove(BEAN));
		Assertions.assertNotSame(pierwszy, zakres.get(BEAN, Object::new));
	}

	/** Poza żądaniem JSF nie ma widoku, więc prośba o bean to błąd w programie. */
	@Test
	void testBrakuWidoku() {
		mapaWidoku = null;

		Assertions.assertThrows(IllegalStateException.class, () -> zakres.get(BEAN, Object::new));
	}
}
