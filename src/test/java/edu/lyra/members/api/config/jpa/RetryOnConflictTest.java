package edu.lyra.members.api.config.jpa;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.environment.TestEnvironmentConfiguration;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.DockerClientFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A use case against a PostgreSQL that refuses it as Aurora DSQL refuses a conflict: at the commit, or at a statement.
 */
@SpringBootTest
@Import({ TestEnvironmentConfiguration.class, TestJwtDecoderConfiguration.class, ConflictingUseCase.class })
@EnabledIf("dockerIsHereOrThisIsCi")
@Tag("spring")
class RetryOnConflictTest {

    @Autowired private ConflictingUseCase  useCase;
    @Autowired private JdbcTemplate        jdbc;
    @Autowired private TransactionTemplate transaction;

    static boolean dockerIsHereOrThisIsCi() {
        return System.getenv("CI") != null || DockerClientFactory.instance().isDockerAvailable();
    }

    @BeforeEach
    void create() {
        this.jdbc.execute("create table written (id int)");
        this.jdbc.execute("create sequence attempts");
    }

    @AfterEach
    void drop() {
        this.jdbc.execute("drop table written");
        this.jdbc.execute("drop function if exists conflict()");
        this.jdbc.execute("drop function if exists refuse()");
        this.jdbc.execute("drop sequence attempts");
    }

    @Test
    void runsAgainWhatTheCommitRefused() {
        this.refuseTheCommit(3);

        this.useCase.write();

        assertThat(this.attempts()).isEqualTo(4);
        assertThat(this.jdbc.queryForObject("select count(*) from written", Integer.class)).isEqualTo(1);
    }

    @Test
    void givesUpAfterThreeRetries() {
        this.refuseTheCommit(100);

        assertThatThrownBy(this.useCase::write).isInstanceOf(ConcurrencyFailureException.class);

        assertThat(this.attempts()).isEqualTo(4);
    }

    @Test
    void leavesAStaleVersionToTheCaller() {
        assertThatThrownBy(this.useCase::writeAStaleVersion).isInstanceOf(OptimisticLockingFailureException.class);

        assertThat(this.attempts()).isEqualTo(1);
    }

    @Test
    void doesNotRunAgainInsideTheTransactionOfACaller() {
        this.refuseTheStatement();

        assertThatThrownBy(() -> this.transaction.executeWithoutResult(status -> this.useCase.writeAndBeRefused()))
                .isInstanceOf(ConcurrencyFailureException.class);

        assertThat(this.attempts()).isEqualTo(1);
    }

    private void refuseTheCommit(final int times) {
        this.jdbc.execute("create function conflict() returns trigger language plpgsql as $$ begin " +
                          "if nextval('attempts') <= " + times + " then raise exception 'OC000' using errcode = " +
                          "'40001'; end if; return null; end $$");
        this.jdbc.execute("create constraint trigger conflict after insert on written " +
                          "deferrable initially deferred for each row execute function conflict()");
    }

    private void refuseTheStatement() {
        this.jdbc.execute("create function refuse() returns void language plpgsql as $$ begin " +
                          "perform nextval('attempts'); raise exception 'OC000' using errcode = '40001'; end $$");
    }

    private long attempts() {
        return this.jdbc.queryForObject("select last_value from attempts", Long.class);
    }

}
