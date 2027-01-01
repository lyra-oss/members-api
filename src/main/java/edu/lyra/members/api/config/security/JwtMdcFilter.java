package edu.lyra.members.api.config.security;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import static java.util.Optional.ofNullable;

import static org.slf4j.MDC.put;
import static org.slf4j.MDC.remove;

/**
 * Says who made a request in each log entry of it, by ids alone: the name and the mail that a token may carry
 * are personal data.
 */
class JwtMdcFilter
        extends OncePerRequestFilter {

    private static final String USER_ID   = "user.id";
    private static final String CLIENT_ID = "client.id";

    @Override
    protected void doFilterInternal(
            final @NonNull HttpServletRequest request,
            final @NonNull HttpServletResponse response,
            final FilterChain filterChain
    )
            throws ServletException, IOException {
        try {
            if(SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwtAuth) {
                final Jwt token = jwtAuth.getToken();
                ofNullable(token.getClaimAsString(TokenClaims.ID)).ifPresent(id -> put(USER_ID, id));
                AuthenticatedPrincipal.clientOf(token).ifPresent(client -> put(CLIENT_ID, client));
            }
            filterChain.doFilter(request, response);
        } finally {
            remove(USER_ID);
            remove(CLIENT_ID);
        }
    }

}
