package it.unibz.inf.ontop.cli;

import org.eclipse.rdf4j.query.MalformedQueryException;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class OntopQueryFailureTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void distinguishesFailedQueryFromEmptyResult() throws Exception {
        String url = "jdbc:h2:mem:ontop_query";
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE TABLE1 (ID INTEGER PRIMARY KEY)");
            Path query = folder.newFile("query.rq").toPath();
            Path output = folder.getRoot().toPath().resolve("result.csv");
            String[] args = {"query", "-m", "src/test/resources/test/simplemapping.obda",
                    "--db-url", url, "--db-user", "sa", "--db-password", "",
                    "-q", query.toString(), "-o", output.toString()};

            Files.writeString(query, "SELECT ?s WHERE { ?s a <http://it.unibz.inf/obda/test/simple#A> }");
            Ontop.getOntopCommandCLI().parse(args).run();
            assertEquals(List.of("s"), Files.readAllLines(output));

            Files.writeString(query, "SELECT ?s WHERE {");
            OntopCommand command = Ontop.getOntopCommandCLI().parse(args);
            RuntimeException error = assertThrows(RuntimeException.class, command::run);
            assertTrue(error.getCause() instanceof MalformedQueryException);
        }
    }
}
