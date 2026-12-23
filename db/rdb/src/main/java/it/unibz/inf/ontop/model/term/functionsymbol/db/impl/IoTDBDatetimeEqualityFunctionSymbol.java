package it.unibz.inf.ontop.model.term.functionsymbol.db.impl;

import com.google.common.collect.ImmutableList;
import it.unibz.inf.ontop.model.term.ImmutableTerm;
import it.unibz.inf.ontop.model.term.TermFactory;
import it.unibz.inf.ontop.model.term.Variable;
import it.unibz.inf.ontop.model.type.DBTermType;

import java.util.function.Function;

/**
 * IoTDB 2.0.12 rejects a direct comparison between a TIMESTAMP column and a
 * TIMESTAMP-typed CAST expression in the WHERE clause. Comparing the epoch
 * value of such expressions avoids the parser bug while leaving column
 * operands untouched.
 */
public class IoTDBDatetimeEqualityFunctionSymbol extends DefaultDBNonStrictDatetimeEqOperator {

	private final String integerCastName;

	protected IoTDBDatetimeEqualityFunctionSymbol(DBTermType rootDBTermType, DBTermType dbBooleanType,
												  String integerCastName) {
		super(rootDBTermType, dbBooleanType);
		this.integerCastName = integerCastName;
	}

	@Override
	public String getNativeDBString(ImmutableList<? extends ImmutableTerm> terms,
									Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		return String.format("(%s = %s)",
				serializeOperand(terms.get(0), termConverter),
				serializeOperand(terms.get(1), termConverter));
	}

	private String serializeOperand(ImmutableTerm term, Function<ImmutableTerm, String> termConverter) {
		String sql = termConverter.apply(term);
		return term instanceof Variable
				? sql
				: String.format("CAST(%s AS %s)", sql, integerCastName);
	}
}
