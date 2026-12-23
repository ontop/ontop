package it.unibz.inf.ontop.dbschema.impl;

import com.google.common.collect.ImmutableList;
import com.google.inject.assistedinject.Assisted;
import com.google.inject.assistedinject.AssistedInject;
import it.unibz.inf.ontop.dbschema.*;
import it.unibz.inf.ontop.exception.MetadataExtractionException;
import it.unibz.inf.ontop.exception.RelationNotFoundInMetadataException;
import it.unibz.inf.ontop.injection.CoreSingletons;
import it.unibz.inf.ontop.model.type.DBTermType;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class IoTDBDBMetadataProvider extends DefaultSchemaDBMetadataProvider {

	@AssistedInject
	IoTDBDBMetadataProvider(@Assisted Connection connection, CoreSingletons coreSingletons)
			throws MetadataExtractionException {
		super(connection, metadata -> new IoTDBQuotedIDFactory(), coreSingletons);
	}

	@Override
	public ImmutableList<RelationID> getRelationIDs() throws MetadataExtractionException {
		String schema = getDefaultSchema();
		try (Statement statement = connection.createStatement();
			 ResultSet resultSet = statement.executeQuery(
					 "SELECT table_name FROM information_schema.tables WHERE database = '"
							 + escapeSqlString(schema.toLowerCase(Locale.ROOT)) + "'")) {
			ImmutableList.Builder<RelationID> builder = ImmutableList.builder();
			while (resultSet.next())
				builder.add(rawIdFactory.createRelationID(schema, resultSet.getString("table_name")));
			return builder.build();
		}
		catch (SQLException e) {
			throw new MetadataExtractionException(e);
		}
	}

	@Override
	public NamedRelationDefinition getRelation(RelationID id0) throws MetadataExtractionException {
		RelationID id = getCanonicalRelationId(id0);
		String schema = getRelationSchema(id);
		String table = getRelationName(id);

		RelationDefinition.AttributeListBuilder builder = DatabaseTableDefinition.attributeListBuilder();
		boolean found = false;
		try (Statement statement = connection.createStatement();
			 ResultSet resultSet = statement.executeQuery(
					 "SELECT column_name, datatype, category FROM information_schema.columns " +
							 "WHERE database = '" + escapeSqlString(schema.toLowerCase(Locale.ROOT)) +
							 "' AND table_name = '" + escapeSqlString(table.toLowerCase(Locale.ROOT)) + "'")) {
			while (resultSet.next()) {
				found = true;
				String columnName = resultSet.getString("column_name");
				String typeName = resultSet.getString("datatype");
				String category = resultSet.getString("category");
				DBTermType termType = dbParameters.getDBTypeFactory().getDBTermType(typeName);
				// TIME and TAG columns form the primary key and are non-nullable in IoTDB.
				boolean isNullable = !isKeyCategory(category);
				builder.addAttribute(rawIdFactory.createAttributeID(columnName), termType,
						typeName, isNullable);
			}
		}
		catch (SQLException e) {
			throw new MetadataExtractionException(e);
		}

		if (!found)
			throw new RelationNotFoundInMetadataException(id, getRelationIDs());

		return new DatabaseTableDefinition(getAllIDs(id), builder);
	}

	@Override
	public void insertIntegrityConstraints(NamedRelationDefinition relation, MetadataLookup metadataLookup)
			throws MetadataExtractionException {
		RelationID id = getCanonicalRelationId(relation.getID());
		try {
			List<QuotedID> primaryKeyColumns = getPrimaryKeyColumns(id);
			if (primaryKeyColumns.isEmpty())
				return;

			UniqueConstraint.Builder builder = UniqueConstraint.primaryKeyBuilder(relation, "PRIMARY");
			for (QuotedID column : primaryKeyColumns)
				builder.addDeterminant(column);
			builder.build();
		}
		catch (SQLException | AttributeNotFoundException e) {
			throw new MetadataExtractionException(e);
		}
	}

	private List<QuotedID> getPrimaryKeyColumns(RelationID id) throws SQLException {
		String schema = getRelationSchema(id);
		String table = getRelationName(id);
		List<QuotedID> timeColumns = new ArrayList<>();
		List<QuotedID> tagColumns = new ArrayList<>();

		try (Statement statement = connection.createStatement();
			 ResultSet resultSet = statement.executeQuery(
					 "SELECT column_name, category FROM information_schema.columns " +
							 "WHERE database = '" + escapeSqlString(schema.toLowerCase(Locale.ROOT)) +
							 "' AND table_name = '" + escapeSqlString(table.toLowerCase(Locale.ROOT)) +
							 "' AND category IN ('TIME', 'TAG')")) {
			while (resultSet.next()) {
				QuotedID column = rawIdFactory.createAttributeID(resultSet.getString("column_name"));
				if ("TIME".equalsIgnoreCase(resultSet.getString("category")))
					timeColumns.add(column);
				else
					tagColumns.add(column);
			}
		}

		timeColumns.addAll(tagColumns);
		return timeColumns;
	}

	private String getDefaultSchema() throws MetadataExtractionException {
		try {
			String schema = connection.getSchema();
			if (schema == null || schema.isEmpty())
				throw new MetadataExtractionException(
						"Unable to obtain the default database: make sure the JDBC URL contains the database name");
			return schema;
		}
		catch (SQLException e) {
			throw new MetadataExtractionException(e);
		}
	}

	private static boolean isKeyCategory(String category) {
		return "TIME".equalsIgnoreCase(category) || "TAG".equalsIgnoreCase(category);
	}

	private static String escapeSqlString(String value) {
		return value.replace("'", "''");
	}
}
