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

class JwtMdcFilter
        extends OncePerRequestFilter {

    private static final String USER_ID    = "user.id";
    private static final String USER_EMAIL = "user.email";
    private static final String USER_NAME  = "user.name";
    private static final String CLIENT_ID  = "client.id";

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
                ofNullable(token.getClaimAsString(TokenClaims.EMAIL)).ifPresent(email -> put(USER_EMAIL, email));
                ofNullable(token.getClaimAsString(TokenClaims.NAME)).ifPresent(name -> put(USER_NAME, name));
                AuthenticatedPrincipal.clientOf(token).ifPresent(client -> put(CLIENT_ID, client));
            }
            filterChain.doFilter(request, response);
        } finally {
            remove(USER_ID);
            remove(USER_EMAIL);
            remove(USER_NAME);
            remove(CLIENT_ID);
        }
    }

}
