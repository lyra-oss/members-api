package edu.lyra.members.api.config.web;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import static java.util.Objects.requireNonNull;

abstract class ProblemDetailsFixture {

    final ProblemDetailsControllerAdvice advice = new ProblemDetailsControllerAdvice();

    static final String DATABASE_MESSAGE =
            "could not execute statement [duplicate key value violates unique constraint] [insert into ADULTS]";

    static ProblemDetail bodyOf(final ResponseEntity<ProblemDetail> response) {
        return requireNonNull(response.getBody());
    }

}
