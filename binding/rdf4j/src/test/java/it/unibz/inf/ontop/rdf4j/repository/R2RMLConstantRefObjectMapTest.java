package it.unibz.inf.ontop.rdf4j.repository;

import com.google.common.collect.ImmutableList;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.sql.SQLException;

public class R2RMLConstantRefObjectMapTest extends AbstractRDF4JTest {

    @BeforeClass
    public static void before() throws IOException, SQLException {
        initR2RML("/r2rml-constant-ref/data.sql", "/r2rml-constant-ref/mapping.ttl");
    }

    @AfterClass
    public static void after() throws SQLException {
        release();
    }

    @Test
    public void matchingJoinProducesConstantTriple() {
        runQueryAndCompare("PREFIX ex: <http://example.org/> SELECT ?v WHERE { ex:order ex:buyer ?v }",
                ImmutableList.of("http://example.org/party"));
    }

    @Test
    public void unmatchedJoinProducesNoTriple() {
        runQueryAndCompare("PREFIX ex: <http://example.org/> SELECT ?v WHERE { ex:order ex:payer ?v }",
                ImmutableList.of());
    }

    @Test
    public void sameLogicalTableNeedsNoJoinCondition() {
        runQueryAndCompare("PREFIX ex: <http://example.org/> SELECT ?v WHERE { ex:order ex:source ?v }",
                ImmutableList.of("http://example.org/sourceSystem"));
    }
}
