package org.wojtekz.akademik.conf;

import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.jta.JtaTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.atomikos.jdbc.AtomikosDataSourceBean;

/**
 * Testy okablowania transakcji. Testy działają na tym samym okablowaniu co aplikacja
 * w Tomcacie ({@link TransakcjeConfiguration}), więc testy wycofania sprawdzają też
 * transakcje produkcyjne; różni się tylko baza.
 */
@SpringJUnitConfig(classes = {TestConfiguration.class})
class TransakcjeConfigurationTest {

	@Autowired
	private PlatformTransactionManager menedzerTransakcji;

	@Autowired
	private ApplicationContext kontekst;

	/**
	 * Transakcjami steruje menedżer JTA (Atomikos), a nie lokalny menedżer JPA.
	 */
	@Test
	void testMenedzeraTransakcjiJta() {
		Assertions.assertInstanceOf(JtaTransactionManager.class, menedzerTransakcji);
	}

	/**
	 * Hibernate dostaje połączenia z puli Atomikosa, która dołącza je do bieżącej
	 * transakcji JTA. Połączenie spoza takiej puli pracuje w trybie autocommit,
	 * więc wycofanie transakcji niczego by na nim nie cofnęło.
	 */
	@Test
	void testZrodlaDanychAtomikosa() {
		LocalContainerEntityManagerFactoryBean fabryka =
				kontekst.getBean("&entityManagerFactory", LocalContainerEntityManagerFactoryBean.class);

		Assertions.assertInstanceOf(AtomikosDataSourceBean.class, fabryka.getDataSource());
	}

	/**
	 * Transakcja ma limit 300 sekund także w wątku innym niż ten, który uruchomił aplikację:
	 * w Tomcacie każde żądanie obsługuje taki właśnie inny wątek. Test pyta Atomikosa, ile czasu
	 * zostało świeżo otwartej transakcji (stąd zapas 10 sekund), zamiast czekać na jej koniec.
	 */
	@Test
	void testLimituCzasuTransakcjiWInnymWatku() throws Exception {
		AtomicLong zostaloMilisekund = new AtomicLong();
		Thread innyWatek = new Thread(() -> new TransactionTemplate(menedzerTransakcji).executeWithoutResult(
				stan -> zostaloMilisekund.set(com.atomikos.icatch.config.Configuration.getCompositeTransactionManager()
						.getCompositeTransaction().getTimeout())));
		innyWatek.start();
		innyWatek.join();

		Assertions.assertTrue(zostaloMilisekund.get() > 290_000 && zostaloMilisekund.get() <= 300_000,
				"----> limit w milisekundach: " + zostaloMilisekund.get());
	}
}
