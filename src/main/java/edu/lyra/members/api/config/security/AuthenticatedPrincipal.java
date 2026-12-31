package edu.lyra.members.api.config.security;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static java.util.Optional.empty;
import static java.util.Optional.ofNullable;

/**
 * The only door through which code outside {@code config} may look at the authenticated principal: feature modules
 * express their authorization decisions against this facade instead of reaching into {@link SecurityContextHolder}/JWT
 * internals (a boundary enforced by an architecture test).
 *
 * @author Esteban Cristóbal Rodríguez
 */
@UtilityClass
public class AuthenticatedPrincipal {

    /**
     * Checks whether the authenticated principal has been granted the {@code ROLE_admin} authority. It is the only
     * role the token carries: whether someone is a parent or a teacher is the application's data, which the policies
     * ask for through the id.
     *
     * @return {@code true} if the current {@link Authentication} carries the {@code ROLE_admin} authority
     */
    public boolean isAdmin() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream().anyMatch(
                granted -> Objects.equals(granted.getAuthority(), "ROLE_admin"));
    }

    /**
     * Refuses a caller whose token lacks any of the permissions. Every use case asks, whatever protocol reached it:
     * what an adapter checked at its own door does not count.
     *
     * @param required the permissions the use case takes, all of them
     *
     * @throws AccessDeniedException if one is missing
     */
    public void requirePermission(final Permission... required) {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        final Set<String> granted = authentication == null ? Set.of() : authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).filter(Objects::nonNull).collect(Collectors.toSet());
        for(final Permission permission : required) {
            if(! granted.contains(permission.authority())) {
                throw new AccessDeniedException("Authenticated user lacks the permission " + permission.scope());
            }
        }
    }

    /**
     * Checks whether the authenticated principal's id matches {@code id}: the "is this the same adult" check every
     * ownership-based authorization decision in the feature modules boils down to.
     *
     * @param id the id to match against the principal's id; may be {@code null} (never matches)
     *
     * @return {@code true} if the principal's id equals {@code id}
     */
    public boolean isSelf(final @Nullable UUID id) {
        return AuthenticatedPrincipal.currentId().map(current -> Objects.equals(current, id)).orElse(false);
    }

    /**
     * Reads the authenticated principal's id from the current JWT's {@link TokenClaims#ID} claim, if any.
     *
     * @return the principal's id, or {@link Optional#empty()} when there is no JWT authentication, or its id
     * claim is missing or is not a valid {@link UUID}
     */
    public Optional<UUID> currentId() {
        try {
            return AuthenticatedPrincipal.currentSubject().map(UUID::fromString);
        } catch(final IllegalArgumentException _) {
            return empty();
        }
    }

    static Optional<String> currentSubject() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if(! (authentication instanceof JwtAuthenticationToken jwtAuth)) {
            return empty();
        }
        return ofNullable(jwtAuth.getToken().getClaimAsString(TokenClaims.ID));
    }

    /**
     * Returns the authenticated principal's id, read from the JWT's {@link TokenClaims#ID} claim — the precondition
     * every self-service write in the feature modules depends on.
     *
     * @return the authenticated principal's id
     *
     * @throws AccessDeniedException if the request carries no JWT bearing an id that is a valid
     *                               {@link UUID}
     * @see #currentId()
     */
    public UUID requireCurrentId() {
        return AuthenticatedPrincipal.currentId().orElseThrow(
                () -> new AccessDeniedException("JWT authentication with a valid user id claim is required"));
    }

}
