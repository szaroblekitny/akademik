package org.wojtekz.akademik.conf;

import org.apache.logging.log4j.Logger;

import java.util.Properties;

import javax.naming.NamingException;
import javax.sql.DataSource;

import org.apache.logging.log4j.LogManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jndi.JndiTemplate;
import org.springframework.orm.jpa.JpaVendorAdapter;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.jta.JtaTransactionManager;

import com.atomikos.icatch.config.UserTransactionService;
import com.atomikos.icatch.config.UserTransactionServiceImp;
import com.atomikos.icatch.jta.UserTransactionImp;
import com.atomikos.icatch.jta.UserTransactionManager;

import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;

/**
 * Ta klasa konfiguruje "produkcyjne" (nietestowe) połączenie z bazą danych.
 * Do testów konfiguracja jest brana z TestConfiguration.
 * 
 * @author Wojciech Zaręba
 *
 */
@Configuration
@EnableTransactionManagement
@Import(AkademikConfiguration.class)
public class MainConfiguration {
	private static Logger logg = LogManager.getLogger();
	
	/**
     * DataSource. Pobiera JNDI dla naszej aplikacji.
     * 
     * @return DataSource brane z zasobu określonego przez JNDI
     * @throws NamingException javax.naming.NamingException
     */
    @Bean
    public DataSource dataSource() throws NamingException {
    	logg.debug("----->>> DataSource bean configuration");
        return (DataSource) new JndiTemplate().lookup("java:comp/env/jdbc/akademik");
    }
	
	/**
	 * Właściwości dla Hibernejta. W zasadzie powinny być w pliku, 
	 * ale tu jest na razie łatwiej.
	 * 
	 * @return właściwosci sterujące Hibernejtem
	 */
	private Properties hibernateProperties() {
	    Properties properties = new Properties();
	    // Bez "hibernate.dialect": Hibernate 6 sam rozpoznaje bazę i jej wersję z połączenia JDBC
	    // i dobiera org.hibernate.dialect.PostgreSQLDialect. Stara klasa PostgreSQL10Dialect
	    // nie istnieje już w hibernate-core 6.6 (przeniesiona do hibernate-community-dialects).
	    properties.setProperty("hibernate.transaction.coordinator_class", "jta");
	    properties.setProperty("hibernate.transaction.jta.platform", "Atomikos");
	    properties.setProperty("hibernate.jta.allowTransactionAccess", "true");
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
	 * Obstługa bazy danych przez uniwersalny kontener. Być może trzeba będzie zmienić,
	 * ale na razie to działa.
	 * <p>
	 * Źródło danych Spring podaje jako parametr (bean {@link #dataSource()}). Gdy w Tomcacie
	 * nie ma zasobu {@code jdbc/akademik}, Spring zatrzymuje start aplikacji
	 * z {@code UnsatisfiedDependencyException} (niespełniona zależność; w przyczynach
	 * {@code BeanCreationException} beana {@code dataSource} i {@code NameNotFoundException}),
	 * a przyczyna jest w logu Tomcata (punkt B4 audytu
	 * po Etapie 2; wcześniejszy {@code catch (NamingException)} był martwym kodem, bo przez
	 * proxy konfiguracji ten wyjątek nigdy do niego nie docierał).
	 *
	 * @param dataSource źródło danych z JNDI
	 * @return LocalContainerEntityManagerFactoryBean z włączonym Hibernejtem
	 *         i szukaniem źródła danych przez JNDI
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
    
    /**
     * Serwis Atomikosa do obsługi transakcji.
     * 
     * @return UserTransactionService
     */
    @Bean(initMethod = "init", destroyMethod = "shutdownForce")
    public UserTransactionService userTransactionService() {
    	UserTransactionService uts = new UserTransactionServiceImp(atomikosProperties());
    	
    	return uts;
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
		
		// disable startup because the userTransactionService above does this
		userTransactionManager.setStartupTransactionService(false);
		// when close is called, should we force transactions to terminate, or not?
		userTransactionManager.setForceShutdown(true);
		
		return userTransactionManager;
	}
	
	/**
	 * JTA UserTransaction Atomikosa. Błąd jest przechwytywany, ale może to błąd?
	 * 
	 * @return UserTransaction
	 */
	@Bean
	@DependsOn("userTransactionService")
	UserTransaction userTransaction() {
		logg.debug("----->>> UserTransaction bean configuration");
		UserTransaction userTransaction = new UserTransactionImp();
		try {
			userTransaction.setTransactionTimeout(300);
		} catch (SystemException se) {
			logg.error("----->>> STRASZNY BŁĄD TRANSAKCJI", se);
		}
		return userTransaction;
	}
	
	/**
	 * PlatformTransactionManager dla aplikacji skonfigurowany jako JTA
	 * i obsługiwany przez Atomikosa.
	 * 
	 * @return PlatformTransactionManager
	 */
	@Bean
	public PlatformTransactionManager transactionManager() {
		logg.debug("----->>> PlatformTransactionManager bean configuration");
		
		JtaTransactionManager transactionManager = new JtaTransactionManager();
		transactionManager.setUserTransaction(userTransaction());
		transactionManager.setTransactionManager(atomikosTransactionManager());
		
		return transactionManager;
	}

}
