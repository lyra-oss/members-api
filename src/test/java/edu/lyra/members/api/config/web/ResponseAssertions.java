package edu.lyra.members.api.config.web;

import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;

public final class ResponseAssertions {

    private ResponseAssertions() {}

    // For an endpoint whose use case says that it did it, and then that there is nothing to do it to.
    public static void assertNoContentThenNotFound(final Supplier<? extends ResponseEntity<?>> endpoint) {
        assertEquals(HttpStatus.NO_CONTENT, endpoint.get().getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, endpoint.get().getStatusCode());
    }

    public static void assertFoundAndNotFound(final @Nullable Object expected, final ResponseEntity<?> found,
                                              final ResponseEntity<?> missing) {
        assertEquals(expected, found.getBody());
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());
    }

}
