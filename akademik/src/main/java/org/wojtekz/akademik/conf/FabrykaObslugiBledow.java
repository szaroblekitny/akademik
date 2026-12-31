package org.wojtekz.akademik.conf;

import jakarta.faces.context.ExceptionHandler;
import jakarta.faces.context.ExceptionHandlerFactory;

/**
 * Tworzy {@link ObslugaBledow} dla każdego żądania. JSF zna tę klasę z {@code faces-config.xml}.
 */
public class FabrykaObslugiBledow extends ExceptionHandlerFactory {

	/**
	 * @param opakowana fabryka z JSF
	 */
	public FabrykaObslugiBledow(ExceptionHandlerFactory opakowana) {
		super(opakowana);
	}

	@Override
	public ExceptionHandler getExceptionHandler() {
		return new ObslugaBledow(getWrapped().getExceptionHandler());
	}
}
