package it.unibz.inf.ontop.model.term.functionsymbol.db.impl;

import com.google.common.collect.ImmutableList;
import it.unibz.inf.ontop.model.term.ImmutableTerm;
import it.unibz.inf.ontop.model.term.TermFactory;
import it.unibz.inf.ontop.model.term.Variable;
import it.unibz.inf.ontop.model.term.functionsymbol.InequalityLabel;
import it.unibz.inf.ontop.model.type.DBTermType;

import java.util.function.Function;

public class IoTDBDatetimeInequalityFunctionSymbol extends DefaultDBDatetimeInequalityOperator {

	private final String integerCastName;

	protected IoTDBDatetimeInequalityFunctionSymbol(InequalityLabel inequalityLabel,
													DBTermType rootDBTermType, DBTermType dbBooleanType,
													String integerCastName) {
		super(inequalityLabel, rootDBTermType, dbBooleanType);
		this.integerCastName = integerCastName;
	}

	@Override
	public String getNativeDBString(ImmutableList<? extends ImmutableTerm> terms,
									Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		return String.format("(%s %s %s)",
				serializeOperand(terms.get(0), termConverter),
				inequalityLabel.getMathString(),
				serializeOperand(terms.get(1), termConverter));
	}

	private String serializeOperand(ImmutableTerm term, Function<ImmutableTerm, String> termConverter) {
		String sql = termConverter.apply(term);
		return term instanceof Variable
				? sql
				: String.format("CAST(%s AS %s)", sql, integerCastName);
	}
}
