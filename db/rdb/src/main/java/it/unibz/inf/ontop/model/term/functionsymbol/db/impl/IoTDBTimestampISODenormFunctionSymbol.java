package it.unibz.inf.ontop.model.term.functionsymbol.db.impl;

import com.google.common.collect.ImmutableList;
import it.unibz.inf.ontop.model.term.ImmutableTerm;
import it.unibz.inf.ontop.model.term.TermFactory;
import it.unibz.inf.ontop.model.type.DBTermType;

import java.util.function.Function;

/**
 * IoTDB accepts ISO date-time strings directly in TIMESTAMP casts. In particular,
 * it does not require (and cannot accept) the string replacements used by the
 * default SQL timestamp denormalizer on a TIMESTAMP expression.
 */
public class IoTDBTimestampISODenormFunctionSymbol extends AbstractTimestampISODenormFunctionSymbol {

	protected IoTDBTimestampISODenormFunctionSymbol(DBTermType timestampType, DBTermType dbStringType) {
		super(timestampType, dbStringType);
	}

	@Override
	public String getNativeDBString(ImmutableList<? extends ImmutableTerm> terms,
									Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		return String.format("CAST(%s AS %s)",
				termConverter.apply(terms.get(0)),
				getTargetType().getCastName());
	}
}
