package org.wojtekz.akademik.conf;

import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;

import javax.sql.XADataSource;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.jta.JtaTransactionManager;

import com.atomikos.icatch.config.UserTransactionService;
import com.atomikos.icatch.config.UserTransactionServiceImp;
import com.atomikos.icatch.jta.UserTransactionImp;
import com.atomikos.icatch.jta.UserTransactionManager;
import com.atomikos.jdbc.AtomikosDataSourceBean;

import jakarta.transaction.UserTransaction;

/**
 * Transakcje JTA (Jakarta Transactions) z menedżerem Atomikos, wspólne dla aplikacji
 * w Tomcacie i dla testów. Różni się tylko źródło danych XA: konfiguracja, która importuje
 * tę klasę, musi dostarczyć bean {@link XADataSource} (w Tomcacie PostgreSQL z JNDI,
 * w testach osobna baza PostgreSQL).
 * <p>
 * Atomikos dołącza do transakcji JTA tylko połączenia ze swojej puli
 * ({@link AtomikosDataSourceBean}). Połączenie spoza niej pracowałoby w trybie autocommit:
 * każde polecenie SQL zatwierdzałoby się od razu, a wycofanie transakcji niczego by nie cofnęło.
 *
 * @author Wojciech Zaręba
 */
@Configuration
public class TransakcjeConfiguration {
	private static final Logger logg = LogManager.getLogger();

	/**
	 * Limit czasu jednej transakcji. Więcej Atomikos domyślnie nie przyjmuje
	 * ({@code com.atomikos.icatch.max_timeout}).
	 */
	private static final int LIMIT_TRANSAKCJI_W_SEKUNDACH = 300;

	/**
	 * Licznik pul połączeń w tej maszynie wirtualnej. Atomikos rejestruje zasoby
	 * w całej maszynie wirtualnej i odrzuca drugi o tej samej nazwie, a testy mają
	 * dwa konteksty Springa (zwykły i webowy dla beanów JSF). Pierwsza pula, czyli
	 * jedyna w Tomcacie, nazywa się zawsze {@code akademik}.
	 */
	private static final AtomicInteger LICZNIK_PUL = new AtomicInteger();

	/**
	 * Właściwości Hibernate'a dla transakcji JTA z Atomikosem. Konfiguracja fabryki
	 * menedżerów encji dokłada je do swoich.
	 *
	 * @return właściwości sterujące transakcjami w Hibernacie
	 */
	public static Properties wlasciwosciHibernateJta() {
		Properties properties = new Properties();
		properties.setProperty("hibernate.transaction.coordinator_class", "jta");
		properties.setProperty("hibernate.transaction.jta.platform", "Atomikos");
		properties.setProperty("hibernate.jta.allowTransactionAccess", "true");
		return properties;
	}

	/**
	 * Właściwości dla Atomikosa. Muszą być przekazane do konstruktora
	 * UserTransactionServiceImp.
	 *
	 * @return właściwości wymagane przez Atomikosa
	 */
	private Properties atomikosProperties() {
		Properties atoProps = new Properties();
		atoProps.setProperty("com.atomikos.icatch.service", "com.atomikos.icatch.standalone.UserTransactionServiceFactory");

		return atoProps;
	}

	/**
	 * Serwis Atomikosa do obsługi transakcji.
	 *
	 * @return UserTransactionService
	 */
	@Bean(initMethod = "init", destroyMethod = "shutdownForce")
	public UserTransactionService userTransactionService() {
		return new UserTransactionServiceImp(atomikosProperties());
	}

	/**
	 * Pula połączeń Atomikosa nad źródłem danych XA. Każde połączenie wzięte w trakcie
	 * transakcji JTA jest do niej dołączane, więc zatwierdza je i wycofuje menedżer
	 * transakcji. Przy jednym zasobie Atomikos zatwierdza transakcję jedną fazą, więc
	 * PostgreSQL nie potrzebuje {@code max_prepared_transactions}.
	 * <p>
	 * Tryb lokalny pozwala używać połączeń także poza transakcją JTA: zapytania z adnotacją
	 * {@code @Query} wołane z beanów JSF nie mają {@code @Transactional}.
	 *
	 * @param xaDataSource źródło danych XA z konfiguracji, która importuje tę klasę
	 * @return źródło danych dla Hibernate'a
	 */
	@Bean(initMethod = "init", destroyMethod = "close")
	@DependsOn("userTransactionService")
	public AtomikosDataSourceBean dataSource(XADataSource xaDataSource) {
		logg.debug("----->>> AtomikosDataSourceBean bean configuration");
		AtomikosDataSourceBean dataSource = new AtomikosDataSourceBean();
		int numerPuli = LICZNIK_PUL.incrementAndGet();
		dataSource.setUniqueResourceName(numerPuli == 1 ? "akademik" : "akademik-" + numerPuli);
		dataSource.setXaDataSource(xaDataSource);
		// przy minimum 1 (wartość domyślna) Atomikos ostrzega przy starcie o wydajności
		dataSource.setMinPoolSize(2);
		dataSource.setMaxPoolSize(10);
		dataSource.setLocalTransactionMode(true);
		return dataSource;
	}

	/**
	 * UserTransactionManager Atomikosa dla JTA.
	 *
	 * @return UserTransactionManager
	 */
	@Bean(initMethod = "init", destroyMethod = "close")
	@DependsOn("userTransactionService")
	public UserTransactionManager atomikosTransactionManager() {
		logg.debug("----->>> UserTransactionManager bean configuration");
		UserTransactionManager userTransactionManager = new UserTransactionManager();

		// serwis uruchamia bean userTransactionService
		userTransactionManager.setStartupTransactionService(false);
		// przy zamknięciu kończy też niedokończone transakcje
		userTransactionManager.setForceShutdown(true);

		return userTransactionManager;
	}

	/**
	 * JTA UserTransaction Atomikosa. Limit czasu ustawia {@link #transactionManager()}.
	 *
	 * @return UserTransaction
	 */
	@Bean
	@DependsOn("userTransactionService")
	public UserTransaction userTransaction() {
		logg.debug("----->>> UserTransaction bean configuration");
		return new UserTransactionImp();
	}

	/**
	 * PlatformTransactionManager dla aplikacji skonfigurowany jako JTA
	 * i obsługiwany przez Atomikosa. Podaje mu limit czasu przy otwieraniu każdej transakcji.
	 * Samo {@code UserTransaction.setTransactionTimeout} by nie wystarczyło: działa tylko w wątku,
	 * który je wywołał, czyli przy starcie aplikacji, a żądania obsługują inne wątki i dostałyby
	 * domyślne 10 sekund Atomikosa.
	 * <p>
	 * Przekroczenie limitu nie przerywa pracy, ale transakcji nie da się już zatwierdzić.
	 *
	 * @return PlatformTransactionManager
	 */
	@Bean
	public PlatformTransactionManager transactionManager() {
		logg.debug("----->>> PlatformTransactionManager bean configuration");

		JtaTransactionManager transactionManager = new JtaTransactionManager();
		transactionManager.setUserTransaction(userTransaction());
		transactionManager.setTransactionManager(atomikosTransactionManager());
		transactionManager.setDefaultTimeout(LIMIT_TRANSAKCJI_W_SEKUNDACH);

		return transactionManager;
	}
}
