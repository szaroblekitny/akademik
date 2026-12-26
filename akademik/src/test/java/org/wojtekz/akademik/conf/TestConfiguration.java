package org.wojtekz.akademik.conf;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.hsqldb.jdbc.pool.JDBCXADataSource;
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
	 * Testowe źródło danych XA: baza HSQL w pamięci operacyjnej. Połączenia z niego
	 * wydaje pula Atomikosa z {@link TransakcjeConfiguration}, tak jak w Tomcacie.
	 * 
	 * @return JDBCXADataSource - baza testowa o nazwie app-db
	 * @throws SQLException gdy HSQLDB nie utworzy źródła danych
	 */
	@Bean
	JDBCXADataSource hsqldbXaDataSource() throws SQLException {
		logg.debug("----->>> hsqldbXaDataSource TEST configuration");
		JDBCXADataSource source = new JDBCXADataSource();
		source.setUrl("jdbc:hsqldb:mem:app-db");
		source.setUser("sa");
				
		return source;
	}
	
	/**
	 * Faktory zarządzania danymi. Skanuje pakiet org.wojtekz.akademik.entity.
	 * 
	 * @param dataSource pula połączeń Atomikosa nad {@link #hsqldbXaDataSource()}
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
		em.setJpaProperties(TransakcjeConfiguration.wlasciwosciHibernateJta());
		em.setEntityManagerFactoryInterface(jakarta.persistence.EntityManagerFactory.class);

		return em;
	}
	
	/**
	 * Adapter JPA dostawcy Hibernate. Dialekt dla bazy HSQL.
	 * Automatyczna generacja struktur danych na podstawie definicji klas
	 * w pakiecie org.wojtekz.akademik.entity.
	 * 
	 * @return HibernateJpaVendorAdapter
	 */
	@Bean
	public HibernateJpaVendorAdapter hibJpaVendorAdapter() {
		logg.debug("----->>> HibernateJpaVendorAdapter TEST configuration");
		HibernateJpaVendorAdapter adapt = new HibernateJpaVendorAdapter();
		adapt.setGenerateDdl(true);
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
