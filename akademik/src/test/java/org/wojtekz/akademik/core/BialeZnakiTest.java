package org.wojtekz.akademik.core;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy porządkowania białych znaków.
 *
 * @author Wojciech Zaręba
 */
class BialeZnakiTest {

	/** Brzegi znikają, a ciąg spacji, tabulatorów i nowych wierszy w środku daje jedną spację. */
	@Test
	void testZwiniecia() {
		Assertions.assertEquals("Anna Maria", BialeZnaki.zwin(" \t Anna \r\n\t Maria\n"));
	}

	/** Puste pole formularza zostaje puste, a brak wartości zostaje brakiem wartości. */
	@Test
	void testPustych() {
		Assertions.assertEquals("", BialeZnaki.zwin("  \n "));
		Assertions.assertNull(BialeZnaki.zwin(null));
	}
}
