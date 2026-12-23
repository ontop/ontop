package it.unibz.inf.ontop.dbschema.impl;

import it.unibz.inf.ontop.dbschema.QuotedID;
import it.unibz.inf.ontop.dbschema.QuotedIDFactory.IDFactoryType;
import org.eclipse.jdt.annotation.NonNullByDefault;

import java.util.Locale;

/**
 * IoTDB identifiers are case-insensitive and are stored in lower case.
 */
@IDFactoryType("IOTDB")
@NonNullByDefault
public class IoTDBQuotedIDFactory extends SQLStandardQuotedIDFactory {

	@Override
	protected QuotedID createFromString(String s) {
		return createFromString(s, QUOTATION_STRING,
				v -> v.toLowerCase(Locale.ROOT), NO_QUOTATION, false);
	}
}
