package org.wojtekz.akademik.conf;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

import javax.sql.DataSource;
import javax.sql.XAConnection;

import org.postgresql.xa.PGXADataSource;
import org.springframework.beans.factory.config.CustomScopeConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.context.request.SessionScope;
import org.wojtekz.akademik.util.DaneTestowe;

@Configuration
@EnableTransactionManagement
@Import({AkademikConfiguration.class, TransakcjeConfiguration.class})
public class TestConfiguration {
	private static final Logger logg = LogManager.getLogger();

	private static final String BAZA_TESTOWA = "akademik_test";
	private static final String ZMIENNA_Z_HASLEM = "AKADEMIK_TEST_HASLO";
	
	/**
	 * W testach jednostkowych nie ma JSF, więc zakres widoku zastępuje zakres sesji: każdy
	 * test ma własną sesję, a w niej jeden egzemplarz beana.
	 *
	 * @return konfigurator zakresów
	 */
	@Bean
	static CustomScopeConfigurer zakresWidoku() {
		CustomScopeConfigurer zakresy = new CustomScopeConfigurer();
		zakresy.addScope(ZakresWidoku.WIDOK, new SessionScope());
		return zakresy;
	}

	/**
	 * Testowe źródło danych XA: baza {@value #BAZA_TESTOWA} w lokalnym PostgreSQL, osobna od bazy
	 * aplikacji i od bazy testów E2E. Tabele zakłada w niej skrypt {@code setup_test.sql}.
	 * Połączenia wydaje pula Atomikosa z {@link TransakcjeConfiguration}, tak jak w Tomcacie.
	 * <p>
	 * Baza zostaje między uruchomieniami testów, więc na początku jest czyszczona z tego, co mogły
	 * zostawić testy przerwane w połowie.
	 *
	 * @return źródło danych bazy testowej
	 * @throws SQLException gdy nie da się połączyć z bazą albo jej wyczyścić
	 */
	@Bean
	PGXADataSource testoweXaDataSource() throws SQLException {
		logg.debug("----->>> testoweXaDataSource TEST configuration");
		PGXADataSource zrodlo = new PGXADataSource();
		zrodlo.setServerNames(new String[] {"localhost"});
		zrodlo.setPortNumbers(new int[] {5432});
		zrodlo.setDatabaseName(BAZA_TESTOWA);
		zrodlo.setUser("tomcat");
		zrodlo.setPassword(hasloBazy());

		XAConnection polaczenieXa = zrodlo.getXAConnection();
		try (Connection polaczenie = polaczenieXa.getConnection(); Statement polecenie = polaczenie.createStatement()) {
			polecenie.execute("TRUNCATE student, pokoj, uzytkownik");
		} finally {
			polaczenieXa.close();
		}
		return zrodlo;
	}

	/**
	 * Hasło przekazuje Surefire w zmiennej środowiskowej, a nie we właściwości systemowej, bo
	 * właściwości zapisuje w raportach z testów.
	 *
	 * @return hasło roli {@code tomcat}
	 */
	private static String hasloBazy() {
		String haslo = System.getenv(ZMIENNA_Z_HASLEM);
		// niezdefiniowaną właściwość Maven przekazuje dosłownie, razem z ${...}
		if (haslo == null || haslo.isBlank() || haslo.startsWith("${")) {
			throw new IllegalStateException("Brak hasła do bazy " + BAZA_TESTOWA + ": ustaw właściwość"
					+ " akademik.e2e.haslo w ~/.m2/settings.xml (opis w README) albo zmienną środowiskową "
					+ ZMIENNA_Z_HASLEM);
		}
		return haslo;
	}
	
	/**
	 * Faktory zarządzania danymi. Skanuje pakiet org.wojtekz.akademik.entity.
	 * 
	 * @param dataSource pula połączeń Atomikosa nad {@link #testoweXaDataSource()}
	 * @return LocalContainerEntityManagerFactoryBean dla puli Atomikosa
	 *          i adaptera Hibernate
	 */
	@Bean
	public LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
		logg.debug("----->>> LocalContainerEntityManagerFactoryBean TEST configuration");
		LocalContainerEntityManagerFactoryBean em = new LocalContainerEntityManagerFactoryBean();
		
		em.setPackagesToScan("org.wojtekz.akademik.entity");
		em.setJtaDataSource(dataSource);
		em.setJpaVendorAdapter(hibJpaVendorAdapter());
		Properties wlasciwosci = TransakcjeConfiguration.wlasciwosciHibernateJta();
		// Tabele zakładają skrypty SQL, a Hibernate tylko sprawdza, czy pasują do encji;
		// brakująca kolumna albo inny typ przerywa testy od razu, z nazwą kolumny w komunikacie.
		wlasciwosci.setProperty("hibernate.hbm2ddl.auto", "validate");
		em.setJpaProperties(wlasciwosci);
		em.setEntityManagerFactoryInterface(jakarta.persistence.EntityManagerFactory.class);

		return em;
	}
	
	/**
	 * Adapter JPA dostawcy Hibernate. Dialekt PostgreSQL Hibernate dobiera sam, po połączeniu.
	 * 
	 * @return HibernateJpaVendorAdapter
	 */
	@Bean
	public HibernateJpaVendorAdapter hibJpaVendorAdapter() {
		logg.debug("----->>> HibernateJpaVendorAdapter TEST configuration");
		HibernateJpaVendorAdapter adapt = new HibernateJpaVendorAdapter();
		adapt.setShowSql(false);
		adapt.setPrepareConnection(true);
		return adapt;
	}
	
	/**
	 * Dane testowe: 3 pokoje i 6 studentów. Do punktu B5 audytu po Etapie 2 ten bean
	 * był w {@link AkademikConfiguration}, czyli także w kontekście aplikacji w Tomcacie.
	 *
	 * @return dane testowe, z repozytoriami wstrzykniętymi przez Springa
	 */
	@Bean
	public DaneTestowe daneTestowe() {
		logg.debug("----->>> daneTestowe TEST configuration");
		return new DaneTestowe();
	}
	
}
