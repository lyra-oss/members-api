package edu.lyra.members.api.config.jpa;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import javax.sql.DataSource;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.environment.Sql;
import edu.lyra.members.api.environment.TestEnvironmentConfiguration;
import edu.lyra.members.api.school.domain.SchoolRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.AuditorAware;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.DockerClientFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * A use case against a PostgreSQL that refuses it as Aurora DSQL refuses a conflict: at the commit, or at a statement.
 * A trigger does it, which only SQL can create.
 */
@SpringBootTest
@Import({ TestEnvironmentConfiguration.class, TestJwtDecoderConfiguration.class, ConflictingUseCase.class })
@EnabledIf("dockerIsHereOrThisIsCi")
@Tag("spring")
class RetryOnConflictTest {

    private final AtomicInteger runs = new AtomicInteger();

    @Autowired private ConflictingUseCase  useCase;
    @Autowired private SchoolRepository    schools;
    @Autowired private DataSource          dataSource;
    @Autowired private TransactionTemplate transaction;
    @MockitoBean private AuditorAware<String> auditor;

    static boolean dockerIsHereOrThisIsCi() {
        return System.getenv("CI") != null || DockerClientFactory.instance().isDockerAvailable();
    }

    @BeforeEach
    void create() {
        when(this.auditor.getCurrentAuditor()).thenReturn(Optional.of("retry-test"));
        this.sql().execute("create sequence refusals");
    }

    @AfterEach
    void drop() {
        this.sql().execute("drop function if exists conflict() cascade");
        this.sql().execute("drop sequence refusals");
        this.schools.deleteAll();
    }

    @Test
    void runsAgainWhatTheCommitRefused() {
        this.refuse("deferred", 3);

        this.useCase.write(this.runs);

        assertThat(this.runs).hasValue(4);
        assertThat(this.schools.count()).isEqualTo(1);
    }

    @Test
    void givesUpAfterThreeRetries() {
        this.refuse("deferred", 100);

        assertThatThrownBy(() -> this.useCase.write(this.runs)).isInstanceOf(ConcurrencyFailureException.class);

        assertThat(this.runs).hasValue(4);
    }

    @Test
    void leavesAStaleVersionToTheCaller() {
        assertThatThrownBy(() -> this.useCase.writeAStaleVersion(this.runs))
                .isInstanceOf(OptimisticLockingFailureException.class);

        assertThat(this.runs).hasValue(1);
    }

    @Test
    void doesNotRunAgainInsideTheTransactionOfACaller() {
        this.refuse("immediate", 100);

        assertThatThrownBy(() -> this.transaction.executeWithoutResult(s -> this.useCase.writeAndFlush(this.runs)))
                .isInstanceOf(ConcurrencyFailureException.class);

        assertThat(this.runs).hasValue(1);
    }

    /** Makes PostgreSQL refuse that many inserts of a school: at the statement, or at the commit. */
    private void refuse(final String when, final int times) {
        this.sql().execute("create function conflict() returns trigger language plpgsql as $$ begin " +
                          "if nextval('refusals') <= " + times + " then raise exception 'OC000' using errcode = " +
                          "'40001'; end if; return null; end $$");
        this.sql().execute("create constraint trigger conflict after insert on schools " +
                          "deferrable initially " + when + " for each row execute function conflict()");
    }

    private Sql sql() {
        return new Sql(this.dataSource::getConnection);
    }

}
