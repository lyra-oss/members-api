package edu.lyra.members.api.config.security;

import java.io.IOException;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerMapping;

/**
 * Writes each request that is refused to the log, for what the caller may not do (403) and for a token that is missing
 * or wrong (401), and answers it as Spring Security does by itself.
 *
 * <p>The path of a request is what the caller typed, so the entry has only the ids in it, and the route that it matched
 * if it got that far.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
class LoggedRefusals
        implements AccessDeniedHandler, AuthenticationEntryPoint {

    private static final Pattern ID = Pattern.compile("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}");

    private final AccessDeniedHandler      forbidden       = new BearerTokenAccessDeniedHandler();
    private final AuthenticationEntryPoint unauthenticated = new BearerTokenAuthenticationEntryPoint();

    @Override
    public void handle(
            final @NonNull HttpServletRequest request,
            final @NonNull HttpServletResponse response,
            final @NonNull AccessDeniedException refusal
    )
            throws IOException, ServletException {
        write(HttpServletResponse.SC_FORBIDDEN, request);
        this.forbidden.handle(request, response, refusal);
    }

    @Override
    public void commence(
            final @NonNull HttpServletRequest request,
            final @NonNull HttpServletResponse response,
            final @NonNull AuthenticationException failure
    )
            throws IOException, ServletException {
        write(HttpServletResponse.SC_UNAUTHORIZED, request);
        this.unauthenticated.commence(request, response, failure);
    }

    private static void write(final int status, final HttpServletRequest request) {
        final Object       route = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        final List<String> ids   = ID.matcher(request.getRequestURI()).results().map(MatchResult::group).toList();
        log.warn("Security event: request-refused status={} method={} route={} ids={} by={}",
                 status, request.getMethod(), route == null ? "-" : route, ids, SecurityEvents.caller());
    }

}
