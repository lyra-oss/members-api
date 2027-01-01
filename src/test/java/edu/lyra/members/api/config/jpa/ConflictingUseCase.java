package edu.lyra.members.api.config.jpa;

import java.util.concurrent.atomic.AtomicInteger;

import edu.lyra.members.api.school.domain.School;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * What {@link RetryOnConflictTest} runs again, annotated as every use case is, counting how often it runs. It is a
 * repository too, so that what the database refuses a flush with is translated as it is for the application's.
 */
@TestComponent
@Repository
@RequiredArgsConstructor
@Transactional
@RetryOnConflict
class ConflictingUseCase {

    private final EntityManager entityManager;

    public void write(final AtomicInteger runs) {
        runs.incrementAndGet();
        final School school = new School();
        school.setName("Conflict");
        this.entityManager.persist(school);
    }

    public void writeAndFlush(final AtomicInteger runs) {
        this.write(runs);
        this.entityManager.flush();
    }

    public void writeAStaleVersion(final AtomicInteger runs) {
        runs.incrementAndGet();
        throw new OptimisticLockingFailureException("stale");
    }

}
