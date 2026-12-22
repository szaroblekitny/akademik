package org.wojtekz.akademik.conf;

import org.apache.logging.log4j.Logger;

import java.util.Properties;

import javax.naming.NamingException;
import javax.sql.DataSource;
import javax.sql.XADataSource;

import org.apache.logging.log4j.LogManager;
import org.springframework.beans.factory.config.CustomScopeConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jndi.JndiTemplate;
import org.springframework.orm.jpa.JpaVendorAdapter;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Ta klasa konfiguruje "produkcyjne" (nietestowe) połączenie z bazą danych.
 * Do testów konfiguracja jest brana z TestConfiguration.
 * 
 * @author Wojciech Zaręba
 *
 */
@Configuration
@EnableTransactionManagement
@Import({AkademikConfiguration.class, BezpieczenstwoConfiguration.class, TransakcjeConfiguration.class})
public class MainConfiguration {
	private static final Logger logg = LogManager.getLogger();
	
	/**
	 * Rejestruje {@link ZakresWidoku} dla beanów stron z tabelami. Metoda jest statyczna,
	 * bo Spring potrzebuje zakresów, zanim utworzy pozostałe beany.
	 *
	 * @return konfigurator zakresów
	 */
	@Bean
	public static CustomScopeConfigurer zakresWidoku() {
		CustomScopeConfigurer zakresy = new CustomScopeConfigurer();
		zakresy.addScope(ZakresWidoku.WIDOK, new ZakresWidoku());
		return zakresy;
	}

	/**
	 * Źródło danych XA (PostgreSQL) z zasobu JNDI Tomcata. Połączenia z niego wydaje pula
	 * Atomikosa z {@link TransakcjeConfiguration}.
	 * 
	 * @return źródło danych XA brane z zasobu określonego przez JNDI
	 * @throws NamingException javax.naming.NamingException
	 */
	@Bean
	public XADataSource xaDataSource() throws NamingException {
		logg.debug("----->>> XADataSource bean configuration");
		return (XADataSource) new JndiTemplate().lookup("java:comp/env/jdbc/akademik");
	}
	
	/**
	 * Właściwości dla Hibernejta. W zasadzie powinny być w pliku, 
	 * ale tu jest na razie łatwiej.
	 * 
	 * @return właściwosci sterujące Hibernejtem
	 */
	private Properties hibernateProperties() {
		Properties properties = new Properties();
		// Bez "hibernate.dialect": Hibernate sam rozpoznaje bazę i jej wersję z połączenia JDBC
		// i dobiera org.hibernate.dialect.PostgreSQLDialect.
		properties.putAll(TransakcjeConfiguration.wlasciwosciHibernateJta());
		properties.setProperty("hibernate.generate_statistics", "false");
		// Pokój studenta (EAGER) Hibernate dociąga osobnym zapytaniem "where id = any (?)",
		// po tyle pokoi naraz, ile mówi ta liczba. Przy 2 jedno wejście na stronę główną
		// dawało zapytanie na każde dwa pokoje (punkt C4 audytu po Etapie 2); przy 32
		// akademik do 32 pokoi dociąga wszystkie jednym zapytaniem
		properties.setProperty("hibernate.default_batch_fetch_size", "32");
		// bez show_sql, format_sql i use_sql_comments (punkt B3 audytu po Etapie 2): show_sql
		// pisał każde zapytanie prosto na System.out, z pominięciem Log4j; zapytania można
		// włączyć w log4j2.xml loggerem org.hibernate.SQL
		
		return properties;
	}
	
	/**
	 * Obstługa bazy danych przez uniwersalny kontener. Być może trzeba będzie zmienić,
	 * ale na razie to działa.
	 * <p>
	 * Źródło danych Spring podaje jako parametr (pula Atomikosa nad beanem {@link #xaDataSource()}). Gdy w Tomcacie
	 * nie ma zasobu {@code jdbc/akademik}, Spring zatrzymuje start aplikacji
	 * z {@code UnsatisfiedDependencyException} (niespełniona zależność; w przyczynach
	 * {@code BeanCreationException} beana {@code xaDataSource} i {@code NameNotFoundException}),
	 * a przyczyna jest w logu Tomcata (punkt B4 audytu
	 * po Etapie 2; wcześniejszy {@code catch (NamingException)} był martwym kodem, bo przez
	 * proxy konfiguracji ten wyjątek nigdy do niego nie docierał).
	 *
	 * @param dataSource pula połączeń Atomikosa
	 * @return LocalContainerEntityManagerFactoryBean z włączonym Hibernejtem
	 *         i pulą połączeń Atomikosa
	 */
	@Bean
	public LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
		logg.debug("----->>> LocalContainerEntityManagerFactoryBean bean configuration");
		LocalContainerEntityManagerFactoryBean em = new LocalContainerEntityManagerFactoryBean();

		em.setPackagesToScan("org.wojtekz.akademik.entity");
		em.setJtaDataSource(dataSource);
	  
		JpaVendorAdapter vendorAdapter = new HibernateJpaVendorAdapter();
		em.setJpaVendorAdapter(vendorAdapter);
		em.setJpaProperties(hibernateProperties());
	  
		return em;
	}

}
