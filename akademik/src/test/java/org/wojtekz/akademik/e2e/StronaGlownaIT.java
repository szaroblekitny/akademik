package org.wojtekz.akademik.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * Test E2E strony głównej: prawdziwa przeglądarka otwiera aplikację wdrożoną w Tomcacie.
 */
class StronaGlownaIT extends PodstawaE2E {

	/**
	 * Strona główna pokazuje nagłówek, menu i tabelę kwaterunków. Tabela czyta studentów
	 * z bazy, więc błąd połączenia z bazą przeniósłby na stronę błędu i nagłówka by nie było.
	 */
	@Test
	void testOtwarciaStronyGlownej() {
		strona.navigate(ADRES);

		assertThat(strona).hasTitle("Akademik");
		assertThat(strona.getByRole(AriaRole.HEADING,
				new Page.GetByRoleOptions().setName("Obsługa akademika"))).isVisible();
		assertThat(element("menu:kwaterowanie")).isVisible();
		assertThat(element("menu:kwaterowanie")).hasText("Kwaterowanie");
	}
}
