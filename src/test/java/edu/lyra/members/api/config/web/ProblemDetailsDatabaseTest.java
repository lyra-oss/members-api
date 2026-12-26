package edu.lyra.members.api.config.web;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import static java.net.URI.create;

import static org.assertj.core.api.Assertions.assertThat;

class ProblemDetailsDatabaseTest
        extends ProblemDetailsFixture {

    private final DatabaseProblemsControllerAdvice databaseAdvice = new DatabaseProblemsControllerAdvice();

    @Test
    void testErrorResponse() {
        final ResponseEntity<ProblemDetail> response =
                databaseAdvice.handleDataIntegrityViolationException(new DuplicateKeyException("duplicate key error"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getType()).isEqualTo(
                create("https://lyra.sagittec.com/problems/constraint-violation"));
        assertThat(problemDetail.getTitle()).isEqualTo("Database constraint violation");
        assertThat(problemDetail.getProperties()).containsEntry("errors", List.of(
                Map.of("code", "UNIQUE_CONSTRAINT",
                       "message", "There already exists a resource with the same constraints")));
        assertThat(problemDetail.getProperties()).containsKey("timestamp");
    }

    @Test
    void theDatabasesOwnMessagesAreNeverReturned() {
        // They name tables, columns and constraints, and can quote the data that collided.
        assertThat(bodyOf(databaseAdvice.handleDataIntegrityViolationException(
                new DuplicateKeyException(DATABASE_MESSAGE))).getDetail())
                .isEqualTo("A resource with the same unique values already exists");
        assertThat(bodyOf(databaseAdvice.handleDataIntegrityViolationException(
                new DataIntegrityViolationException(DATABASE_MESSAGE))).getDetail())
                .isEqualTo("The change conflicts with other data that refers to this resource");
    }

    @Test
    void aUniqueViolationReportedByHibernateIsADuplicate() {
        final DataIntegrityViolationException violation = new DataIntegrityViolationException(
                DATABASE_MESSAGE,
                new ConstraintViolationException(DATABASE_MESSAGE, new SQLException(), ConstraintKind.UNIQUE, "UK"));
        assertThat(bodyOf(databaseAdvice.handleDataIntegrityViolationException(violation)).getType())
                .isEqualTo(create("https://lyra.sagittec.com/problems/constraint-violation"));
    }

    @Test
    void anyOtherConstraintReportedByHibernateIsNotADuplicate() {
        final DataIntegrityViolationException violation = new DataIntegrityViolationException(
                DATABASE_MESSAGE,
                new ConstraintViolationException(DATABASE_MESSAGE, new SQLException(), ConstraintKind.OTHER, "FK"));
        assertThat(bodyOf(databaseAdvice.handleDataIntegrityViolationException(violation)).getType())
                .isEqualTo(create("https://lyra.sagittec.com/problems/referential-integrity-violation"));
    }

    @Test
    void aConcurrentChangeIsAConflictWorthRetrying() {
        final ResponseEntity<ProblemDetail> response = databaseAdvice.handleConcurrencyFailureException(
                new OptimisticLockingFailureException(DATABASE_MESSAGE));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(bodyOf(response).getType()).isEqualTo(
                create("https://lyra.sagittec.com/problems/concurrent-modification"));
    }

    @Test
    void testDataIntegrityViolationErrorResponse() {
        final ResponseEntity<ProblemDetail> response = databaseAdvice.handleDataIntegrityViolationException(
                new DataIntegrityViolationException("foreign key constraint violated"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getType()).isEqualTo(
                create("https://lyra.sagittec.com/problems/referential-integrity-violation"));
        assertThat(problemDetail.getTitle()).isEqualTo("Referential integrity constraint violation");
        assertThat(problemDetail.getProperties()).containsKey("timestamp");
    }

}
