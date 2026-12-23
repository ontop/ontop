package it.unibz.inf.ontop.dbschema;

import it.unibz.inf.ontop.dbschema.impl.IoTDBQuotedIDFactory;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class IoTDBQuotedIDFactoryTest {

	@Test
	public void testCaseFoldingWithRootLocale() {
		Locale previousLocale = Locale.getDefault();
		try {
			Locale.setDefault(Locale.forLanguageTag("tr-TR"));

			QuotedIDFactory idFactory = new IoTDBQuotedIDFactory();
			assertEquals("title", idFactory.createAttributeID("TITLE").getName());
			assertEquals("sensör", idFactory.createAttributeID("SENSÖR").getName());
		} finally {
			Locale.setDefault(previousLocale);
		}
	}
}
