package it.unibz.inf.ontop.rdf4j.repository;

import it.unibz.inf.ontop.injection.OntopSQLOWLAPIConfiguration;
import org.eclipse.rdf4j.repository.RepositoryException;
import org.junit.Test;

import java.io.StringReader;

import static org.junit.Assert.assertThrows;

public class OntopRepositoryCloseTest {

    private static OntopRepository createRepository() {
        return OntopRepository.defaultRepository(OntopSQLOWLAPIConfiguration.defaultBuilder()
                .r2rmlMappingReader(new StringReader("<urn:orders> <urn:predicate> ["))
                .jdbcUrl("jdbc:h2:mem:repository-close")
                .jdbcDriver("org.h2.Driver")
                .build());
    }

    @Test
    public void closeBeforeInit() throws Exception {
        createRepository().close();
    }

    @Test
    public void closeAfterInvalidMapping() throws Exception {
        try (OntopRepository repository = createRepository()) {
            assertThrows(RepositoryException.class, repository::init);
        }
    }
}
