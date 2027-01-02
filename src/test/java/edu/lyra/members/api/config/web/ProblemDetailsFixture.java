package edu.lyra.members.api.config.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import static java.net.URI.create;
import static java.util.Objects.requireNonNull;

import static org.assertj.core.api.Assertions.assertThat;

abstract class ProblemDetailsFixture {

    final ProblemDetailsControllerAdvice advice = new ProblemDetailsControllerAdvice();

    static final String DATABASE_MESSAGE =
            "could not execute statement [duplicate key value violates unique constraint] [insert into ADULTS]";

    static ProblemDetail bodyOf(final ResponseEntity<ProblemDetail> response) {
        return requireNonNull(response.getBody());
    }

    // What every problem the API answers with has; the type is the last segment of its URI.
    static ProblemDetail assertProblem(final ResponseEntity<ProblemDetail> response, final HttpStatus status,
                                       final String type, final String title) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problem = bodyOf(response);
        assertThat(problem.getType()).isEqualTo(create("https://lyra.sagittec.com/problems/" + type));
        assertThat(problem.getTitle()).isEqualTo(title);
        assertThat(problem.getProperties()).containsKey("timestamp");
        return problem;
    }

}
