package edu.lyra.members.api.config.jpa;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/** Where a JPA transaction goes with a replica: only the database can tell which one of the two was asked. */
@DataJpaTest(properties = { "spring.datasource.url=jdbc:h2:mem:writer;DB_CLOSE_DELAY=-1",
                            "members.database.reader-url=jdbc:h2:mem:reader" })
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ ReadReplica.class, FixedAuditorConfiguration.class })
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Tag("spring")
class ReadReplicaRoutingTest {

    @Autowired
    private PlatformTransactionManager transactions;

    @Autowired
    private EntityManager entityManager;

    @Test
    void aReadOnlyTransactionAsksTheReplicaAndAnyOtherOneTheDatabase() {
        assertThat(this.databaseAsked(true)).isEqualToIgnoringCase("reader");
        assertThat(this.databaseAsked(false)).isEqualToIgnoringCase("writer");
        assertThat(this.databaseAsked(true)).isEqualToIgnoringCase("reader");
    }

    @Test
    void aReadOnlyCallThatJoinsAWritingTransactionStaysOnTheDatabase() {
        final TransactionTemplate writing = new TransactionTemplate(this.transactions);

        final String asked = writing.execute(_ -> this.databaseAsked(true));

        assertThat(asked).isEqualToIgnoringCase("writer");
    }

    private String databaseAsked(final boolean readOnly) {
        final TransactionTemplate transaction = new TransactionTemplate(this.transactions);
        transaction.setReadOnly(readOnly);
        return transaction.execute(_ -> (String) this.entityManager.createNativeQuery("select database()")
                                                                   .getSingleResult());
    }

}
