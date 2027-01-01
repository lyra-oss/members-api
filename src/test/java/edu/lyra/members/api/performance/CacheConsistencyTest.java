package edu.lyra.members.api.performance;

import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.environment.Sql;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import javax.sql.DataSource;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/** Which reads trust the cache: proven by changing a row without the application knowing. */
@SpringBootTest
@Import({ TestJwtDecoderConfiguration.class, StatementCountSeed.class })
@EnabledIf("dockerIsHereOrThisIsCi")
@Tag("spring")
class CacheConsistencyTest
        extends ValkeyFixture {

    @Autowired private StatementCountSeed         seed;
    @Autowired private SchoolRepository           schools;
    @Autowired private KidRepository              kids;
    @Autowired private DataSource                 database;
    @Autowired private PlatformTransactionManager transactions;

    @Test
    void trustsTheCacheOnlyWhileNothingIsWritten() {
        final Map<String, UUID> ids = this.seed.store();
        final UUID school = ids.get("school");
        final String stored = this.nameOf(school, true);

        // As another writer would, with the next version: Hibernate keeps an entry until it sees a newer one.
        new Sql(this.database::getConnection).update(
                "update schools set name = 'Changed behind the cache', optlock = optlock + 1 where id = ?",
                school);

        assertThat(this.nameOf(school, true)).isEqualTo(stored);
        assertThat(this.nameOf(school, false)).isEqualTo("Changed behind the cache");
        assertThat(this.nameOf(school, true)).isEqualTo("Changed behind the cache");
    }

    @Test
    void trustsACachedQueryOnlyWhileNothingIsWritten() {
        final Map<String, UUID> ids = this.seed.store();
        final UUID classroom = ids.get("classroom");
        assertThat(this.read(true, () -> this.kids.countByClassroomId(classroom))).isEqualTo(3);

        new Sql(this.database::getConnection).update("delete from kids where id = ?", ids.get("kid"));

        assertThat(this.read(true, () -> this.kids.countByClassroomId(classroom))).isEqualTo(3);
        assertThat(this.read(false, () -> this.kids.countByClassroomId(classroom))).isEqualTo(2);
        assertThat(this.read(true, () -> this.kids.countByClassroomId(classroom))).isEqualTo(2);
    }

    private String nameOf(final UUID school, final boolean readOnly) {
        return this.read(readOnly, () -> this.schools.findById(school).orElseThrow().getName());
    }

    private <T> T read(final boolean readOnly, final Supplier<T> query) {
        final TransactionTemplate transaction = new TransactionTemplate(this.transactions);
        transaction.setReadOnly(readOnly);
        return transaction.execute(status -> query.get());
    }

}
