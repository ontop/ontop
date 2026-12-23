package it.unibz.inf.ontop.docker.lightweight.iotdb;

import com.google.common.collect.ImmutableSet;
import it.unibz.inf.ontop.dbschema.*;
import it.unibz.inf.ontop.dbschema.impl.JDBCMetadataProviderFactory;
import it.unibz.inf.ontop.docker.lightweight.AbstractDockerRDF4JTest;
import it.unibz.inf.ontop.docker.lightweight.IoTDBLightWeightTest;
import it.unibz.inf.ontop.injection.OntopSQLCoreConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@IoTDBLightWeightTest
public class IoTDBTest extends AbstractDockerRDF4JTest {

	private static final String OBDA_FILE = "/iotdb/test.obda";
	private static final String PROPERTIES_FILE = "/iotdb/test.properties";
	private static final String DATABASE = "iotdb_test";
	private static final String ADMIN_URL = "jdbc:iotdb://localhost:6667/?sql_dialect=table";
	private static final String DATABASE_URL = "jdbc:iotdb://localhost:6667/" + DATABASE + "?sql_dialect=table";
	private static final String PREFIX = "PREFIX : <http://example.org/iotdb/>\n";
	private static boolean initialized = false;

	@BeforeAll
	public static void before() throws Exception {
		Class.forName("org.apache.iotdb.jdbc.IoTDBDriver");
		createTestDatabase();
		initOBDA(OBDA_FILE, null, PROPERTIES_FILE);
		initialized = true;
	}

	@AfterAll
	public static void after() {
		if (initialized)
			release();
	}

	private static void createTestDatabase() throws SQLException {
		try (Connection connection = DriverManager.getConnection(ADMIN_URL, "root", "root");
			 Statement statement = connection.createStatement()) {
			statement.execute("DROP DATABASE IF EXISTS " + DATABASE);
			statement.execute("CREATE DATABASE " + DATABASE);
		}

		try (Connection connection = DriverManager.getConnection(DATABASE_URL, "root", "root");
			 Statement statement = connection.createStatement()) {
			statement.execute("CREATE TABLE sensor (" +
					"time TIMESTAMP TIME, device STRING TAG, site STRING TAG, " +
					"temperature DOUBLE FIELD, label TEXT FIELD, flag BOOLEAN FIELD, " +
					"measurement_count INT64 FIELD)");
			statement.execute("CREATE TABLE sensor_detail (" +
					"time TIMESTAMP TIME, device STRING TAG, city STRING FIELD)");
			statement.execute("CREATE TABLE types (" +
					"time TIMESTAMP TIME, tag STRING TAG, s STRING FIELD, txt TEXT FIELD, " +
					"b BOOLEAN FIELD, i32 INT32 FIELD, i64 INT64 FIELD, f FLOAT FIELD, " +
					"d DOUBLE FIELD, dt DATE FIELD, bl BLOB FIELD)");
			statement.execute("INSERT INTO sensor(time, device, site, temperature, label, flag, measurement_count) VALUES " +
					"(1000, 'd1', 's1', 21.5, 'ok', TRUE, 1), " +
					"(2000, 'd2', 's2', 19.0, NULL, FALSE, 2), " +
					"(3000, 'd1', 's2', 25.0, 'hot', TRUE, 3)");
			statement.execute("INSERT INTO sensor_detail(time, device, city) VALUES (4000, 'd1', 'Berlin')");
		}
	}

	@Test
	public void testMetadataPrimaryKeyAndTypes() throws Exception {
		Properties properties = new Properties();
		try (InputStream stream = IoTDBTest.class.getResourceAsStream(PROPERTIES_FILE)) {
			assertNotNull(stream);
			properties.load(stream);
		}

		OntopSQLCoreConfiguration configuration = OntopSQLCoreConfiguration.defaultBuilder()
				.properties(properties)
				.build();
		JDBCMetadataProviderFactory metadataProviderFactory = configuration.getInjector()
				.getInstance(JDBCMetadataProviderFactory.class);

		try (Connection connection = DriverManager.getConnection(
				properties.getProperty("jdbc.url"),
				properties.getProperty("jdbc.user"),
				properties.getProperty("jdbc.password"))) {
			MetadataProvider metadataProvider = metadataProviderFactory.getMetadataProvider(connection);
			ImmutableMetadata metadata = ImmutableMetadata.extractImmutableMetadata(metadataProvider);
			Map<String, NamedRelationDefinition> relations = metadata.getAllRelations().stream()
					.collect(Collectors.toMap(
							r -> r.getID().getComponents().get(RelationID.TABLE_INDEX).getName(),
							Function.identity()));

			NamedRelationDefinition sensor = relations.get("sensor");
			assertNotNull(sensor);
			assertTrue(sensor.getPrimaryKey().isPresent());
			assertEquals(3, sensor.getPrimaryKey().get().getAttributes().size());
			assertEquals(ImmutableSet.of("time", "device", "site"),
					sensor.getPrimaryKey().get().getAttributes().stream()
							.map(a -> a.getID().getName())
							.collect(Collectors.toSet()));
			assertTrue(sensor.getForeignKeys().isEmpty());
			assertFalse(sensor.getAttribute(sensor.getPrimaryKey().get().getAttributes().get(0).getID()).isNullable());

			NamedRelationDefinition types = relations.get("types");
			assertNotNull(types);
			assertTrue(types.getPrimaryKey().isPresent());
			assertEquals(2, types.getPrimaryKey().get().getAttributes().size());
			assertEquals(11, types.getAttributes().size());
			Map<String, Attribute> attributes = types.getAttributes().stream()
					.collect(Collectors.toMap(a -> a.getID().getName(), Function.identity()));
			assertEquals(ImmutableSet.of("TIMESTAMP", "STRING", "TEXT", "BOOLEAN", "INT32", "INT64",
							"FLOAT", "DOUBLE", "DATE", "BLOB"),
					attributes.values().stream()
							.map(a -> a.getTermType().getName())
							.collect(Collectors.toSet()));
			assertFalse(attributes.get("tag").isNullable());
			assertTrue(attributes.get("txt").isNullable());
		}
	}

	@Test
	public void testCount() {
		String query = PREFIX + "SELECT (COUNT(?s) AS ?v) WHERE { ?s a :Sensor }";
		executeAndCompareValues(query, ImmutableSet.of("\"3\"^^xsd:integer"));
	}

	@Test
	public void testValues() {
		String query = PREFIX + "SELECT ?v WHERE { " +
				"?s a :Sensor ; :device ?v . " +
				"VALUES ?v { \"d1\" \"d2\" } }";
		executeAndCompareValues(query, ImmutableSet.of(
				"\"d1\"^^xsd:string", "\"d2\"^^xsd:string"));
	}

	@Test
	public void testLimitOffset() {
		String query = PREFIX + "SELECT ?v WHERE { ?s a :Sensor ; :device ?v } ORDER BY ?v LIMIT 1 OFFSET 1";
		executeAndCompareValues(query, ImmutableSet.of("\"d1\"^^xsd:string"));
	}

	@Test
	public void testOptionalAndCoalesce() {
		String query = PREFIX + "SELECT ?v WHERE { " +
				"?s a :Sensor . " +
				"OPTIONAL { ?s :label ?label } " +
				"BIND(COALESCE(?label, \"none\") AS ?v) }";
		executeAndCompareValues(query, ImmutableSet.of(
				"\"ok\"^^xsd:string", "\"hot\"^^xsd:string", "\"none\"^^xsd:string"));
	}

	@Test
	public void testOptionalJoin() {
		String query = PREFIX + "SELECT (COUNT(?s) AS ?v) WHERE { " +
				"?s a :Sensor . " +
				"OPTIONAL { ?s :hasDetail ?d . ?d :city ?city } }";
		executeAndCompareValues(query, ImmutableSet.of("\"3\"^^xsd:integer"));
	}

	@Test
	public void testUnion() {
		String query = PREFIX + "SELECT ?v WHERE { " +
				"{ ?s a :Sensor ; :device ?v } UNION { ?s a :Sensor ; :site ?v } }";
		executeAndCompareValues(query, ImmutableSet.of(
				"\"d1\"^^xsd:string", "\"d2\"^^xsd:string",
				"\"s1\"^^xsd:string", "\"s2\"^^xsd:string"));
	}

	@Test
	public void testStringConcat() {
		String query = PREFIX + "SELECT ?v WHERE { " +
				"?s a :Sensor ; :device ?d ; :site ?site . " +
				"BIND(CONCAT(?d, \"-\", ?site) AS ?v) }";
		executeAndCompareValues(query, ImmutableSet.of(
				"\"d1-s1\"^^xsd:string", "\"d2-s2\"^^xsd:string", "\"d1-s2\"^^xsd:string"));
	}

	@Test
	public void testStringLengthAndUpperCase() {
		executeAndCompareValues(PREFIX + "SELECT ?v WHERE { " +
						"?s a :Sensor ; :device ?d . BIND(STRLEN(?d) AS ?v) }",
				ImmutableSet.of("\"2\"^^xsd:integer"));
		executeAndCompareValues(PREFIX + "SELECT ?v WHERE { " +
						"?s a :Sensor ; :device ?d . BIND(UCASE(?d) AS ?v) }",
				ImmutableSet.of("\"D1\"^^xsd:string", "\"D2\"^^xsd:string"));
	}

	@Test
	public void testSha1() {
		String query = PREFIX + "SELECT ?v WHERE { " +
				"?s a :Sensor ; :device ?d . " +
				"BIND(SHA1(?d) AS ?v) }";
		executeAndCompareValues(query, ImmutableSet.of(
				"\"ee17560c8b77385b5bb8d8687820f9b82f3fdcdf\"^^xsd:string",
				"\"ce9ed66d82df7ce028a8623498350e2fb4412132\"^^xsd:string"));
	}

	@Test
	public void testIf() {
		String query = PREFIX + "SELECT ?v WHERE { " +
				"?s a :Sensor ; :temperature ?t . " +
				"BIND(IF(?t > 20, \"warm\", \"cold\") AS ?v) }";
		executeAndCompareValues(query, ImmutableSet.of(
				"\"warm\"^^xsd:string", "\"cold\"^^xsd:string"));
	}

	@Test
	public void testCastToDouble() {
		String query = PREFIX + "SELECT ?v WHERE { " +
				"?s a :Sensor ; :measurementCount ?count . " +
				"BIND(xsd:double(?count) AS ?v) }";
		executeAndCompareValues(query, ImmutableSet.of(
				"\"1.0\"^^xsd:double", "\"2.0\"^^xsd:double", "\"3.0\"^^xsd:double"));
	}

	@Test
	public void testNestedSubquery() {
		String query = PREFIX + "SELECT ?v WHERE { " +
				"{ SELECT (COUNT(?s) AS ?v) WHERE { ?s a :Sensor } } " +
				"FILTER(?v > 0) }";
		executeAndCompareValues(query, ImmutableSet.of("\"3\"^^xsd:integer"));
	}

	@Test
	public void testConstantQuery() {
		String query = "SELECT ?v WHERE { BIND(\"constant\" AS ?v) }";
		executeAndCompareValues(query, ImmutableSet.of("\"constant\"^^xsd:string"));
	}

	@Test
	public void testTypedProperties() {
		executeAndCompareValues(PREFIX + "SELECT ?v WHERE { ?s a :Sensor ; :temperature ?v }",
				ImmutableSet.of("\"21.5\"^^xsd:double", "\"19.0\"^^xsd:double",
						"\"25.0\"^^xsd:double"));
		executeAndCompareValues(PREFIX + "SELECT ?v WHERE { ?s a :Sensor ; :measurementCount ?v }",
				ImmutableSet.of("\"1\"^^xsd:integer", "\"2\"^^xsd:integer", "\"3\"^^xsd:integer"));
		executeAndCompareValues(PREFIX + "SELECT ?v WHERE { ?s a :Sensor ; :flag ?v }",
				ImmutableSet.of("\"true\"^^xsd:boolean", "\"false\"^^xsd:boolean"));
	}

	@Test
	public void testTimestampProperty() {
		String query = PREFIX + "SELECT ?v WHERE { ?s a :Sensor ; :timestamp ?v }";
		executeAndCompareValues(query, ImmutableSet.of(
				"\"1970-01-01T00:00:01\"^^xsd:dateTime",
				"\"1970-01-01T00:00:02\"^^xsd:dateTime",
				"\"1970-01-01T00:00:03\"^^xsd:dateTime"));
	}

	@Test
	public void testStringBefore() {
		String filter = "?s a :Sensor ; :device ?d . FILTER(CONTAINS(?d, \"1\")) ";
		executeAndCompareValues(PREFIX + "SELECT ?v WHERE { " + filter +
						"BIND(STRBEFORE(?d, \"1\") AS ?v) }",
				ImmutableSet.of("\"d\"^^xsd:string"));
		executeAndCompareValues(PREFIX + "SELECT ?v WHERE { " +
						"?s a :Sensor ; :device ?d . BIND(STRBEFORE(?d, \"x\") AS ?v) }",
				ImmutableSet.of("\"\"^^xsd:string"));
	}
}
