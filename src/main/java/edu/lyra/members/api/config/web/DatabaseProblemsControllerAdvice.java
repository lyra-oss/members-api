package edu.lyra.members.api.config.web;

import java.util.List;
import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import static org.springframework.http.HttpStatus.CONFLICT;

/**
 * Answers the failures the database reports - a duplicate, a broken reference, a concurrent change - as problem
 * details, without ever returning the database's own messages.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@ControllerAdvice
class DatabaseProblemsControllerAdvice {

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDataIntegrityViolationException(
            final DataIntegrityViolationException ex
    ) {
        if(isDuplicate(ex)) {
            log.debug("Rejected a duplicate", ex);
            //@formatter:off
            return ProblemDetailBuilder.forStatus(CONFLICT)
                    .type("https://lyra.sagittec.com/problems/constraint-violation")
                    .title("Database constraint violation")
                    .detail("A resource with the same unique values already exists")
                    .errors(List.of(Map.of(
                            "code", "UNIQUE_CONSTRAINT",
                            "message", "There already exists a resource with the same constraints")))
                    .build();
            //@formatter:on
        }
        log.warn("The database rejected a change", ex);
        //@formatter:off
        return ProblemDetailBuilder.forStatus(CONFLICT)
                .type("https://lyra.sagittec.com/problems/referential-integrity-violation")
                .title("Referential integrity constraint violation")
                .detail("The change conflicts with other data that refers to this resource")
                .build();
        //@formatter:on
    }

    // JPA reports a unique violation with the general exception: only Hibernate's cause tells it apart.
    private static boolean isDuplicate(final DataIntegrityViolationException ex) {
        return ex instanceof DuplicateKeyException ||
               ex.getCause() instanceof ConstraintViolationException violation &&
               violation.getKind() == ConstraintKind.UNIQUE;
    }

    /**
     * Reports that another request changed the same data first, so this one may simply be tried again.
     *
     * @param ex the optimistic or pessimistic locking failure
     *
     * @return a 409 problem
     */
    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<ProblemDetail> handleConcurrencyFailureException(final ConcurrencyFailureException ex) {
        log.debug("Rejected a concurrent change", ex);
        return ProblemDetailBuilder.forStatus(CONFLICT)
                                   .type("https://lyra.sagittec.com/problems/concurrent-modification")
                                   .title("Concurrent modification")
                                   .detail("Another request changed the same data at the same time; try again")
                                   .build();
    }

}
