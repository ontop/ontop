package it.unibz.inf.ontop.rdf4j.repository;

import com.google.common.collect.ImmutableList;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.sql.SQLException;

public class R2RMLSharedColumnTest extends AbstractRDF4JTest {

    @BeforeClass
    public static void before() throws IOException, SQLException {
        initR2RML("/r2rml-shared-columns/data.sql", "/r2rml-shared-columns/mapping.ttl");
    }

    @AfterClass
    public static void after() throws SQLException {
        release();
    }

    @Test
    public void subjectAndObjectShareAColumnInTheSameRow() {
        runQueryAndCompare("SELECT ?v WHERE { <http://example.org/shipment/1/7> <http://example.org/origin> ?v }",
                ImmutableList.of("http://example.org/site/1/31"));
    }

    @Test
    public void subjectAndGraphShareAColumnOnTheChildSide() {
        runQueryAndCompare("SELECT ?v WHERE { GRAPH <http://example.org/graph/1> { "
                        + "<http://example.org/shipment/1/7> <http://example.org/destination> ?v } }",
                ImmutableList.of("http://example.org/site/1/42"));
    }
}
