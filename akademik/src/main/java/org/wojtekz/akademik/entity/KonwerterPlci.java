package org.wojtekz.akademik.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Konwertuje enumerator {@link Plec} na kod zapisywany w bazie danych
 * ({@code K} lub {@code M}) i odwrotnie - z bazy na wartość enumeratora.
 * <p>
 * Hibernate przepuszcza przez ten konwerter wszystkie wartości enumeracji i z wyników
 * sam buduje ograniczenie kolumny w schemacie tworzonym z encji: {@code CHECK (plec IN ('K', 'M'))}.
 * 
 * @author Wojciech Zareba
 *
 */
@Converter
public class KonwerterPlci implements AttributeConverter<Plec, String> {

	@Override
	public String convertToDatabaseColumn(Plec attribute) {
		if ( attribute == null ) {
			return null;
		}

		return attribute.getCode();
	}

	@Override
	public Plec convertToEntityAttribute(String dbData) {
		if (dbData == null || dbData.isEmpty()) {
			return null;
		}

		return Plec.fromCode(dbData);
	}

}
