package org.wojtekz.akademik.util;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

/**
 * Wpisy logu jednej klasy zebrane w pamięci, do sprawdzania w testach.
 * <p>
 * Appender Log4j podpięty na czas testu do loggera wskazanej klasy, obok appenderów
 * z {@code log4j2-test.xml}, więc wpisy trafiają też normalnie na konsolę i do pliku.
 * Użycie: {@link #podepnij(Class)} przed testem, {@link #close()} po nim.
 */
public final class ZapisLogu extends AbstractAppender implements AutoCloseable {

	private final Logger logger;
	private final List<String> wpisy = new CopyOnWriteArrayList<>();

	private ZapisLogu(Logger logger) {
		super("ZapisLogu", null, null, true, Property.EMPTY_ARRAY);
		this.logger = logger;
	}

	/**
	 * Zaczyna zbierać wpisy loggera podanej klasy.
	 *
	 * @param klasa klasa, której logger zapisujemy (nazwa loggera = pełna nazwa klasy)
	 * @return zapis logu, do zamknięcia po teście
	 */
	public static ZapisLogu podepnij(Class<?> klasa) {
		Logger logger = (Logger) LogManager.getLogger(klasa);
		ZapisLogu zapis = new ZapisLogu(logger);
		zapis.start();
		logger.addAppender(zapis);
		return zapis;
	}

	@Override
	public void append(LogEvent zdarzenie) {
		wpisy.add(zdarzenie.getLevel() + " " + zdarzenie.getMessage().getFormattedMessage());
	}

	/**
	 * @return zebrane wpisy w kolejności zapisu, każdy jako poziom, spacja i treść,
	 *         np. {@code WARN Nieudane logowanie: nieznany login}
	 */
	public List<String> wpisy() {
		return List.copyOf(wpisy);
	}

	/** Odpina appender od loggera. */
	@Override
	public void close() {
		logger.removeAppender(this);
		stop();
	}
}
