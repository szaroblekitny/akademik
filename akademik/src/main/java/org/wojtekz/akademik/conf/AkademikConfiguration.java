package org.wojtekz.akademik.conf;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.annotation.PersistenceExceptionTranslationPostProcessor;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

/**
 * Klasa konfiguracyjna aplikacji. Zawiera definicje beanów springa w formie klasy,
 * co oznacza, że nie jest konieczny plik konfiguracyjny xml do definiowania beanów Springa.
 * <p>W plikach są konfiguracje persystencji, dostępu do danych i logowania log4j.
 * <p>{@link EnableMethodSecurity} włącza sprawdzanie ról z adnotacji {@code @PreAuthorize}
 * na metodach usług. Jest tutaj, a nie w {@code BezpieczenstwoConfiguration}, bo tę klasę
 * importuje też konfiguracja testów, więc ochrona działa również w testach jednostkowych.
 * 
 * @author Wojtek Zaręba
 *
 */
@Configuration
@ComponentScan(basePackages={"org.wojtekz.akademik.core", "org.wojtekz.akademik.service", "org.wojtekz.akademik.namedbean"})
@EnableJpaRepositories("org.wojtekz.akademik.repo")
@EnableMethodSecurity
public class AkademikConfiguration {
	private static final Logger logg = LogManager.getLogger();
	
	/**
	 * Postprocesor tłumaczący wyjątki JPA/Hibernate'a na wyjątki Springa (DataAccessException).
	 * Metoda jest statyczna, bo zwraca BeanPostProcessor: Spring może ją wywołać
	 * bez tworzenia obiektu tej klasy konfiguracyjnej, więc sama konfiguracja
	 * przechodzi potem normalnie przez wszystkie postprocesory.
	 *
	 * @return postprocesor tłumaczenia wyjątków
	 */
	@Bean
	public static PersistenceExceptionTranslationPostProcessor exceptionTranslation() {
		logg.debug("----->>> PersistenceExceptionTranslationPostProcessor bean configuration");
		return new PersistenceExceptionTranslationPostProcessor();
	}

	/**
	 * Walidator Jakarta Validation dla beanów: sprawdza encje według adnotacji na ich polach.
	 * {@code LocalValidatorFactoryBean} jest jednocześnie fabryką i samym walidatorem,
	 * więc beany wstrzykują go jako {@link jakarta.validation.Validator}.
	 *
	 * @return walidator z implementacją Hibernate Validator
	 */
	@Bean
	public LocalValidatorFactoryBean walidator() {
		return new LocalValidatorFactoryBean();
	}
	
}
