package edu.lyra.members.api.config.web;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static java.util.Objects.requireNonNull;

abstract class ProblemDetailsFixture {

    final ProblemDetailsControllerAdvice advice = new ProblemDetailsControllerAdvice();

    static final String DATABASE_MESSAGE =
            "could not execute statement [duplicate key value violates unique constraint] [insert into ADULTS]";

    static ProblemDetail bodyOf(final ResponseEntity<ProblemDetail> response) {
        return requireNonNull(response.getBody());
    }

    @RestController
    static class DummyController {

        @SuppressWarnings("unused")
        @PostMapping("/dummy")
        void dummy(final @RequestBody DummyRequest request) {
            // Intentionally empty: only the request binding and validation are exercised
        }

    }

    record DummyRequest(String value) {}

}
