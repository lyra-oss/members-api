package edu.lyra.members.api.config.security;

import java.io.IOException;
import java.util.UUID;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerMapping;

import static org.assertj.core.api.Assertions.assertThat;

class LoggedRefusalsTest {

    private final LoggedRefusals refusals = new LoggedRefusals();

    @RegisterExtension
    final RecordedLog log = RecordedLog.of(LoggedRefusals.class);

    @AfterEach
    void forgetTheCaller() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void aForbiddenRequestIsWrittenByItsRouteAndIdsAndAnsweredAsSuch()
            throws ServletException, IOException {
        final UUID caller = UUID.randomUUID();
        final UUID kid    = UUID.randomUUID();
        TestAuthentication.authenticateAs(caller);
        final MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/v0/kids/" + kid);
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/kids/{id}");
        final MockHttpServletResponse response = new MockHttpServletResponse();

        this.refusals.handle(request, response, new AccessDeniedException("Ana may not"));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(this.log.messages()).containsExactly(
                "Security event: request-refused status=403 method=DELETE route=/kids/{id} ids=[%s] by=%s"
                        .formatted(kid, caller));
    }

    @Test
    void whatACallerTypedIntoThePathStaysOutOfTheLog()
            throws ServletException, IOException {
        final MockHttpServletRequest  request  = new MockHttpServletRequest("GET", "/v0/kids/ana.gil@example.com");
        final MockHttpServletResponse response = new MockHttpServletResponse();

        this.refusals.commence(request, response, new BadCredentialsException("no"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getHeader("WWW-Authenticate")).startsWith("Bearer");
        assertThat(this.log.messages()).containsExactly(
                "Security event: request-refused status=401 method=GET route=- ids=[] by=-");
    }

}
