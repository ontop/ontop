package it.unibz.inf.ontop.model.type.impl;

import com.google.common.collect.ImmutableMap;
import com.google.inject.assistedinject.Assisted;
import com.google.inject.assistedinject.AssistedInject;
import it.unibz.inf.ontop.model.type.*;

import java.util.Map;

public class IoTDBDBTypeFactory extends DefaultSQLDBTypeFactory {

	public static final String INT32_STR = "INT32";
	public static final String INT64_STR = "INT64";
	public static final String STRING_STR = "STRING";

	@AssistedInject
	protected IoTDBDBTypeFactory(@Assisted TermType rootTermType, @Assisted TypeFactory typeFactory) {
		super(createIoTDBTypeMap(rootTermType, typeFactory), createIoTDBCodeMap());
	}

	protected static Map<String, DBTermType> createIoTDBTypeMap(TermType rootTermType, TypeFactory typeFactory) {
		TermTypeAncestry rootAncestry = rootTermType.getAncestry();
		Map<String, DBTermType> map = createDefaultSQLTypeMap(rootTermType, typeFactory);
		RDFDatatype xsdDecimal = typeFactory.getXsdDecimalDatatype();

		map.put(INT32_STR, new NumberDBTermType(INT32_STR, rootAncestry,
				typeFactory.getXsdIntegerDatatype(), DBTermType.Category.INTEGER));
		map.put(INT64_STR, new NumberDBTermType(INT64_STR, rootAncestry,
				typeFactory.getXsdIntegerDatatype(), DBTermType.Category.INTEGER));
		map.put(STRING_STR, new StringDBTermType(STRING_STR, rootAncestry,
				typeFactory.getXsdStringDatatype()));
		map.put(TIMESTAMP_STR, new DatetimeDBTermType(TIMESTAMP_STR, rootAncestry,
				typeFactory.getXsdDatetimeDatatype(), false));
		// IoTDB has no DECIMAL type. Arithmetic still runs on DOUBLE, but
		// keeping a dedicated decimal DB term type lets conversions preserve
		// decimal lexical precision instead of silently exposing binary floats.
		map.put(DECIMAL_STR, new NumberDBTermType(DECIMAL_STR, DOUBLE_STR, rootAncestry,
				xsdDecimal, DBTermType.Category.DECIMAL));

		return map;
	}

	protected static ImmutableMap<DefaultTypeCode, String> createIoTDBCodeMap() {
		Map<DefaultTypeCode, String> map = createDefaultSQLCodeMap();
		map.put(DefaultTypeCode.STRING, STRING_STR);
		map.put(DefaultTypeCode.LARGE_INTEGER, INT64_STR);
		map.put(DefaultTypeCode.HEXBINARY, BLOB_STR);
		map.put(DefaultTypeCode.DATETIMESTAMP, TIMESTAMP_STR);
		return ImmutableMap.copyOf(map);
	}

	@Override
	public String getDBTrueLexicalValue() {
		return "true";
	}

	@Override
	public String getDBFalseLexicalValue() {
		return "false";
	}
}
