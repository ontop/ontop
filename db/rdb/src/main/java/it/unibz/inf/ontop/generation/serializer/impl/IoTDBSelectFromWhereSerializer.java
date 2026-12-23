package it.unibz.inf.ontop.generation.serializer.impl;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import it.unibz.inf.ontop.generation.algebra.SelectFromWhereWithModifiers;
import it.unibz.inf.ontop.generation.serializer.SelectFromWhereSerializer;
import it.unibz.inf.ontop.dbschema.DBParameters;
import it.unibz.inf.ontop.injection.OntopSQLCoreSettings;
import it.unibz.inf.ontop.model.term.TermFactory;

@Singleton
public class IoTDBSelectFromWhereSerializer extends DefaultSelectFromWhereSerializer implements SelectFromWhereSerializer {

	@Inject
	private IoTDBSelectFromWhereSerializer(TermFactory termFactory, OntopSQLCoreSettings settings) {
		super(new DefaultSQLTermSerializer(termFactory), settings);
	}

	@Override
	public QuerySerialization serialize(SelectFromWhereWithModifiers selectFromWhere, DBParameters dbParameters) {
		return selectFromWhere.acceptVisitor(
				new DefaultRelationVisitingSerializer(dbParameters.getQuotedIDFactory()) {

					@Override
					protected String serializeLimitOffset(long limit, long offset, boolean noSortCondition) {
						return String.format("LIMIT %d\nOFFSET %d", limit, offset);
					}
				});
	}
}
