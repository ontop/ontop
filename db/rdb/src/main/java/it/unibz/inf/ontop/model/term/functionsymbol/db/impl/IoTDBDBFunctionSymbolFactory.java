package it.unibz.inf.ontop.model.term.functionsymbol.db.impl;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableTable;
import com.google.common.collect.Table;
import com.google.inject.Inject;
import it.unibz.inf.ontop.iq.node.VariableNullability;
import it.unibz.inf.ontop.model.term.DBConstant;
import it.unibz.inf.ontop.model.term.ImmutableTerm;
import it.unibz.inf.ontop.model.term.TermFactory;
import it.unibz.inf.ontop.model.term.functionsymbol.InequalityLabel;
import it.unibz.inf.ontop.model.term.functionsymbol.db.DBBooleanFunctionSymbol;
import it.unibz.inf.ontop.model.term.functionsymbol.db.DBConcatFunctionSymbol;
import it.unibz.inf.ontop.model.term.functionsymbol.db.DBFunctionSymbol;
import it.unibz.inf.ontop.model.term.functionsymbol.db.DBFunctionSymbolSerializer;
import it.unibz.inf.ontop.model.term.functionsymbol.db.DBTypeConversionFunctionSymbol;
import it.unibz.inf.ontop.model.type.DBTermType;
import it.unibz.inf.ontop.model.type.DBTypeFactory;
import it.unibz.inf.ontop.model.type.TypeFactory;

import java.math.BigDecimal;
import java.util.function.Function;
import java.util.stream.Collectors;

public class IoTDBDBFunctionSymbolFactory extends AbstractSQLDBFunctionSymbolFactory {

	private static final String NOW_STR = "NOW";

	@Inject
	protected IoTDBDBFunctionSymbolFactory(TypeFactory typeFactory) {
		super(createIoTDBRegularFunctionTable(typeFactory), typeFactory);
	}

	protected static ImmutableTable<String, Integer, DBFunctionSymbol> createIoTDBRegularFunctionTable(
			TypeFactory typeFactory) {
		DBTypeFactory dbTypeFactory = typeFactory.getDBTypeFactory();
		DBTermType abstractRootDBType = dbTypeFactory.getAbstractRootDBType();

		Table<String, Integer, DBFunctionSymbol> table =
				HashBasedTable.create(createDefaultRegularFunctionTable(typeFactory));

		table.put(UCASE_STR, 1, table.get(UPPER_STR, 1));
		table.put(LCASE_STR, 1, table.get(LOWER_STR, 1));
		table.put(CHAR_LENGTH_STR, 1, table.get(LENGTH_STR, 1));
		table.put(SUBSTR_STR, 2, table.get(SUBSTRING_STR, 2));
		table.put(SUBSTR_STR, 3, table.get(SUBSTRING_STR, 3));
		table.remove(RIGHT_STR, 2);
		table.remove(NULLIF_STR, 2);

		DBFunctionSymbol nowFunctionSymbol = new DefaultSQLSimpleTypedDBFunctionSymbol(
				NOW_STR, 0, dbTypeFactory.getDBDateTimestampType(), false, abstractRootDBType);
		table.put(CURRENT_TIMESTAMP_STR, 0, nowFunctionSymbol);

		return ImmutableTable.copyOf(table);
	}

	@Override
	protected String serializeContains(ImmutableList<? extends ImmutableTerm> terms,
									   Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		return String.format("(STRPOS(CAST(%s AS STRING), CAST(%s AS STRING)) > 0)",
				termConverter.apply(terms.get(0)), termConverter.apply(terms.get(1)));
	}

	@Override
	protected String serializeStrBefore(ImmutableList<? extends ImmutableTerm> terms,
										Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		String str = String.format("CAST(%s AS STRING)", termConverter.apply(terms.get(0)));
		String before = String.format("CAST(%s AS STRING)", termConverter.apply(terms.get(1)));
		String start = String.format(
				"CAST(LEAST(CAST(1 AS INT32), CAST(LENGTH(%s) AS INT32)) AS INT32)", str);
		String length = String.format(
				"CAST(GREATEST(STRPOS(%s, %s) - 1, 0) AS INT32)", str, before);
		return String.format("SUBSTRING(%s, %s, %s)", str, start, length);
	}

	@Override
	protected String serializeStrAfter(ImmutableList<? extends ImmutableTerm> terms,
									   Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		String str = termConverter.apply(terms.get(0));
		String delimiter = termConverter.apply(terms.get(1));
		String position = String.format(
				"CAST(STRPOS(CAST(%1$s AS STRING), CAST(%2$s AS STRING)) AS INT32)",
				str, delimiter);
		String delimiterLength = String.format("CAST(LENGTH(CAST(%s AS STRING)) AS INT32)", delimiter);
		String strLength = String.format("CAST(LENGTH(CAST(%s AS STRING)) AS INT32)", str);

		return String.format(
				"SUBSTRING(CAST(%1$s AS STRING), " +
						"CAST(LEAST(%3$s + %4$s, %5$s) AS INT32), " +
						"CAST(SIGN(%3$s) * GREATEST(%5$s - (%3$s + %4$s) + 1, CAST(0 AS INT32)) AS INT32))",
				str, delimiter, position, delimiterLength, strLength);
	}

	@Override
	protected String serializeMD5(ImmutableList<? extends ImmutableTerm> terms,
								  Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		return String.format("TO_HEX(MD5(%s))", termConverter.apply(terms.get(0)));
	}

	@Override
	protected String serializeSHA1(ImmutableList<? extends ImmutableTerm> terms,
								   Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		return String.format("TO_HEX(SHA1(%s))", termConverter.apply(terms.get(0)));
	}

	@Override
	protected String serializeSHA256(ImmutableList<? extends ImmutableTerm> terms,
									 Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		return String.format("TO_HEX(SHA256(%s))", termConverter.apply(terms.get(0)));
	}

	@Override
	protected String serializeSHA384(ImmutableList<? extends ImmutableTerm> terms,
									 Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		throw new UnsupportedOperationException("SHA384() is not supported by IoTDB");
	}

	@Override
	protected String serializeSHA512(ImmutableList<? extends ImmutableTerm> terms,
									 Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		return String.format("TO_HEX(SHA512(%s))", termConverter.apply(terms.get(0)));
	}

	@Override
	protected String serializeDateTimeNormWithTZ(ImmutableList<? extends ImmutableTerm> terms,
												 Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		return String.format("CAST(%s AS STRING)", termConverter.apply(terms.get(0)));
	}

	@Override
	protected String serializeDateTimeNormNoTZ(ImmutableList<? extends ImmutableTerm> terms,
											   Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		return serializeDateTimeNormWithTZ(terms, termConverter, termFactory);
	}

	@Override
	protected DBConcatFunctionSymbol createNullRejectingDBConcat(int arity) {
		return new NullRejectingDBConcatFunctionSymbol(CONCAT_STR, arity, dbStringType, abstractRootDBType,
				(terms, termConverter, termFactory) -> {
					String arguments = terms.stream()
							.map(termConverter)
							.collect(Collectors.joining(", "));
					String nullChecks = terms.stream()
							.map(termConverter)
							.map(t -> t + " IS NULL")
							.collect(Collectors.joining(" OR "));
					return String.format("(CASE WHEN %s THEN CAST(NULL AS STRING) " +
							"ELSE CAST(CONCAT(%s) AS STRING) END)", nullChecks, arguments);
				});
	}

	@Override
	protected DBConcatFunctionSymbol createDBConcatOperator(int arity) {
		return new NullToleratingDBConcatFunctionSymbol(CONCAT_OP_STR, arity,
				dbStringType, abstractRootDBType, true);
	}

	@Override
	protected DBConcatFunctionSymbol createRegularDBConcat(int arity) {
		return new NullToleratingDBConcatFunctionSymbol(CONCAT_STR, arity,
				dbStringType, abstractRootDBType, false);
	}

	@Override
	public DBFunctionSymbol getDBRight() {
		return new DBFunctionSymbolWithSerializerImpl("DB_RIGHT",
				ImmutableList.of(abstractRootDBType, abstractRootDBType), dbStringType, false,
				(terms, termConverter, termFactory) -> {
					String str = termConverter.apply(terms.get(0));
					String length = termConverter.apply(terms.get(1));
					return String.format("SUBSTRING(CAST(%s AS STRING), LENGTH(CAST(%s AS STRING)) - %s + 1)",
							str, str, length);
				});
	}

	@Override
	public DBFunctionSymbol getDBNullIf() {
		throw new UnsupportedOperationException("NULLIF is not supported by IoTDB");
	}

	@Override
	protected String serializeCheckAndConvertBoolean(ImmutableList<? extends ImmutableTerm> terms,
													 Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		String term = termConverter.apply(terms.get(0));
		return String.format("(CASE WHEN CAST(%1$s AS DOUBLE) = 0 THEN 'false' " +
						"WHEN %1$s = '' THEN 'false' " +
						"WHEN %1$s = 'NaN' THEN 'false' " +
						"ELSE 'true' END)",
				term);
	}

	@Override
	protected String serializeCheckAndConvertBooleanFromString(ImmutableList<? extends ImmutableTerm> terms,
															   Function<ImmutableTerm, String> termConverter,
															   TermFactory termFactory) {
		String term = termConverter.apply(terms.get(0));
		return String.format("CASE WHEN %1$s='1' THEN 'true' " +
						"WHEN UPPER(%1$s) LIKE 'TRUE' THEN 'true' " +
						"WHEN %1$s='0' THEN 'false' " +
						"WHEN UPPER(%1$s) LIKE 'FALSE' THEN 'false' " +
						"ELSE CAST(NULL AS STRING) END",
				term);
	}

	@Override
	protected String serializeCheckAndConvertDouble(ImmutableList<? extends ImmutableTerm> terms,
													Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		String term = termConverter.apply(terms.get(0));
		return String.format("CASE WHEN REGEXP_LIKE(CAST(%1$s AS STRING), %2$s) " +
						"THEN CAST(%1$s AS DOUBLE) ELSE CAST(NULL AS DOUBLE) END",
				term, numericPattern);
	}

	@Override
	protected String serializeCheckAndConvertFloat(ImmutableList<? extends ImmutableTerm> terms,
												   Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		String term = termConverter.apply(terms.get(0));
		return String.format("CASE WHEN REGEXP_LIKE(CAST(%1$s AS STRING), %2$s) " +
						"AND (CAST(%1$s AS FLOAT) NOT BETWEEN -3.40E38 AND -1.18E-38 AND " +
						"CAST(%1$s AS FLOAT) NOT BETWEEN 1.18E-38 AND 3.40E38 AND " +
						"CAST(%1$s AS FLOAT) != 0) THEN CAST(NULL AS FLOAT) " +
						"WHEN REGEXP_LIKE(CAST(%1$s AS STRING), %2$s) THEN CAST(%1$s AS FLOAT) " +
						"ELSE CAST(NULL AS FLOAT) END",
				term, numericPattern);
	}

	@Override
	protected String serializeCheckAndConvertDecimal(ImmutableList<? extends ImmutableTerm> terms,
													 Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		String term = termConverter.apply(terms.get(0));
		return String.format("CASE WHEN REGEXP_LIKE(CAST(%1$s AS STRING), %2$s) " +
						"THEN CAST(%1$s AS DOUBLE) ELSE CAST(NULL AS DOUBLE) END",
				term, numericNonFPPattern);
	}

	@Override
	protected String serializeCheckAndConvertStringFromDecimal(ImmutableList<? extends ImmutableTerm> terms,
															   Function<ImmutableTerm, String> termConverter,
															   TermFactory termFactory) {
		return String.format("CAST(%s AS STRING)", termConverter.apply(terms.get(0)));
	}

	@Override
	protected String serializeCheckAndConvertDateFromString(ImmutableList<? extends ImmutableTerm> terms,
															Function<ImmutableTerm, String> termConverter,
															TermFactory termFactory) {
		String term = termConverter.apply(terms.get(0));
		return String.format("CASE WHEN REGEXP_LIKE(CAST(%1$s AS STRING), %2$s) " +
						"THEN CAST(%1$s AS DATE) ELSE CAST(NULL AS DATE) END",
				term, datePattern4);
	}

	@Override
	protected String getUUIDNameInDialect() {
		throw new UnsupportedOperationException("UUID() is not supported by IoTDB");
	}

	@Override
	protected String serializeTz(ImmutableList<? extends ImmutableTerm> terms,
								 Function<ImmutableTerm, String> termConverter, TermFactory termFactory) {
		throw new UnsupportedOperationException("TZ() is not supported by IoTDB");
	}

	@Override
	public DBBooleanFunctionSymbol getDBRegexpMatches2() {
		// IoTDB REGEXP_LIKE is a full-string match; add substring semantics.
		return new DBBooleanFunctionSymbolWithSerializerImpl(
				REGEXP_LIKE_STR + "2",
				ImmutableList.of(abstractRootDBType, abstractRootDBType),
				dbBooleanType,
				false,
				(terms, termConverter, termFactory) -> String.format(
						"REGEXP_LIKE(CAST(%s AS STRING), " +
								"CONCAT('(?s:.*)(?:', CAST(%s AS STRING), ')(?s:.*)'))",
						termConverter.apply(terms.get(0)),
						termConverter.apply(terms.get(1))));
	}

	@Override
	public DBBooleanFunctionSymbol getDBRegexpMatches3() {
		// IoTDB accepts flags only inline, not as a third argument.
		return new DBBooleanFunctionSymbolWithSerializerImpl(
				REGEXP_LIKE_STR + "3",
				ImmutableList.of(abstractRootDBType, abstractRootDBType, abstractRootDBType),
				dbBooleanType,
				false,
				(terms, termConverter, termFactory) -> String.format(
						"REGEXP_LIKE(CAST(%s AS STRING), " +
								"CONCAT('(?', CAST(%s AS STRING), ')(?s:.*)(?:', " +
								"CAST(%s AS STRING), ')(?s:.*)'))",
						termConverter.apply(terms.get(0)),
						termConverter.apply(terms.get(2)),
						termConverter.apply(terms.get(1))));
	}

	@Override
	protected DBTypeConversionFunctionSymbol createDateTimeDenormFunctionSymbol(DBTermType timestampType) {
		return new IoTDBTimestampISODenormFunctionSymbol(timestampType, dbStringType);
	}

	@Override
	protected String serializeCheckAndConvertDateTimeFromString(ImmutableList<? extends ImmutableTerm> terms,
																Function<ImmutableTerm, String> termConverter,
																TermFactory termFactory) {
		// Keep the value as text here; the timestamp denormalizer performs the
		// single CAST that IoTDB needs.
		return termConverter.apply(terms.get(0));
	}

	@Override
	protected DBFunctionSymbol createDBSum(DBTermType termType, boolean isDistinct) {
		if (termType.getCategory() == DBTermType.Category.INTEGER) {
			return new NullIgnoringDBSumFunctionSymbol(termType, isDistinct) {
				@Override
				public String getNativeDBString(ImmutableList<? extends ImmutableTerm> terms,
												Function<ImmutableTerm, String> termConverter,
												TermFactory termFactory) {
					String sum = super.getNativeDBString(terms, termConverter, termFactory);
					// IoTDB SUM returns DOUBLE. Reject sums that exceed the exact
					// integer range instead of silently rounding or saturating.
					String absoluteSum = String.format("SUM(ABS(%s))", termConverter.apply(terms.get(0)));
					return String.format(
							"CASE WHEN %s >= 9007199254740992.0 " +
									"THEN CAST('integer SUM exceeds exact DOUBLE range' AS %s) " +
									"ELSE CAST(%s AS %s) END",
							absoluteSum, dbIntegerType.getCastName(), sum, dbIntegerType.getCastName());
				}
			};
		}
		return super.createDBSum(termType, isDistinct);
	}

	@Override
	protected DBFunctionSymbol createCheckAndConvertDecimalFunctionSymbol() {
		return new IoTDBDecimalCheckFunctionSymbol(
				abstractRootDBType, dbDecimalType, this::serializeCheckAndConvertDecimal);
	}

	@Override
	protected DBFunctionSymbol createCheckAndConvertStringFromDecimalFunctionSymbol() {
		return new IoTDBDecimalToStringCheckFunctionSymbol(
				dbDecimalType, dbStringType, this::serializeCheckAndConvertStringFromDecimal);
	}

	@Override
	protected DBBooleanFunctionSymbol createNonStrictDatetimeEquality() {
		return new IoTDBDatetimeEqualityFunctionSymbol(
				abstractRootDBType, dbBooleanType, dbIntegerType.getCastName());
	}

	@Override
	protected DBBooleanFunctionSymbol createDatetimeInequality(InequalityLabel inequalityLabel) {
		return new IoTDBDatetimeInequalityFunctionSymbol(
				inequalityLabel, abstractRootDBType, dbBooleanType, dbIntegerType.getCastName());
	}

	private static String canonicalDecimal(String value) {
		BigDecimal decimal = new BigDecimal(value);
		return decimal.signum() == 0
				? "0"
				: decimal.stripTrailingZeros().toPlainString();
	}

	private static class IoTDBDecimalCheckFunctionSymbol extends UnaryCastDBFunctionSymbolWithSerializerImpl {

		protected IoTDBDecimalCheckFunctionSymbol(DBTermType inputType, DBTermType targetType,
												  DBFunctionSymbolSerializer serializer) {
			super("DB_CHECK_AND_CONVERT_DECIMAL", inputType, targetType, false, serializer);
		}

		@Override
		protected ImmutableTerm buildTermAfterEvaluation(ImmutableList<ImmutableTerm> newTerms,
														 TermFactory termFactory,
														 VariableNullability variableNullability) {
			ImmutableTerm term = newTerms.get(0);
			if (term.isNull())
				return term;
			if (term instanceof DBConstant) {
				try {
					return termFactory.getDBConstant(
							canonicalDecimal(((DBConstant) term).getValue()), getTargetType());
				} catch (NumberFormatException e) {
					return termFactory.getNullConstant();
				}
			}
			return super.buildTermAfterEvaluation(newTerms, termFactory, variableNullability);
		}
	}

	private static class IoTDBDecimalToStringCheckFunctionSymbol extends UnaryCastDBFunctionSymbolWithSerializerImpl {

		protected IoTDBDecimalToStringCheckFunctionSymbol(DBTermType inputType, DBTermType targetType,
														  DBFunctionSymbolSerializer serializer) {
			super("DB_CHECK_AND_CONVERT_STRING_FROM_DECIMAL", inputType, targetType, false, serializer);
		}

		@Override
		protected ImmutableTerm buildTermAfterEvaluation(ImmutableList<ImmutableTerm> newTerms,
														 TermFactory termFactory,
														 VariableNullability variableNullability) {
			ImmutableTerm term = newTerms.get(0);
			if (term.isNull())
				return term;
			if (term instanceof DBConstant)
				return termFactory.getDBConstant(((DBConstant) term).getValue(), getTargetType());
			return super.buildTermAfterEvaluation(newTerms, termFactory, variableNullability);
		}
	}
}
