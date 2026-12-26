package edu.lyra.members.api.config.web;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import static java.net.URI.create;
import static java.time.OffsetDateTime.now;
import static java.time.ZoneId.systemDefault;

import static org.springframework.http.ResponseEntity.status;

/**
 * Builds the RFC 9457 problem details every error response of the API shares, stamped with the time of the failure.
 *
 * @author Esteban Cristóbal Rodríguez
 */
final class ProblemDetailBuilder {

    private final HttpStatus    status;
    private final ProblemDetail problemDetail;

    ProblemDetailBuilder(final HttpStatus status) {
        this.status        = status;
        this.problemDetail = ProblemDetail.forStatus(status);
        this.problemDetail.setProperty("timestamp", now(systemDefault()));
    }

    static ProblemDetailBuilder forStatus(final HttpStatus status) {
        return new ProblemDetailBuilder(status);
    }

    ProblemDetailBuilder type(final String type) {
        this.problemDetail.setType(create(type));
        return this;
    }

    ProblemDetailBuilder title(final String title) {
        this.problemDetail.setTitle(title);
        return this;
    }

    ProblemDetailBuilder detail(final @Nullable String detail) {
        this.problemDetail.setDetail(detail);
        return this;
    }

    ProblemDetailBuilder errors(final Object errors) {
        this.problemDetail.setProperty("errors", errors);
        return this;
    }

    ResponseEntity<ProblemDetail> build() {
        return status(this.status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(this.problemDetail);
    }

    ProblemDetail buildDetail() {
        return this.problemDetail;
    }

}
