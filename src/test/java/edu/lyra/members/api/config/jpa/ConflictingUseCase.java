package edu.lyra.members.api.config.jpa;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** What {@link RetryOnConflictTest} runs again, annotated as every use case is. */
@TestComponent
@RequiredArgsConstructor
@Transactional
@RetryOnConflict
class ConflictingUseCase {

    private final JdbcTemplate jdbc;

    public void write() {
        this.jdbc.update("insert into written values (1)");
    }

    public void writeAStaleVersion() {
        this.jdbc.queryForObject("select nextval('attempts')", Long.class);
        throw new OptimisticLockingFailureException("stale");
    }

    public void writeAndBeRefused() {
        this.jdbc.execute("select refuse()");
    }

}
