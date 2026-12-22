package org.wojtekz.akademik.conf;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.jta.JtaTransactionManager;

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
}
