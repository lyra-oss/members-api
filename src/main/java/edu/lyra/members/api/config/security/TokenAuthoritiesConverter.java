package edu.lyra.members.api.config.security;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.NonNull;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Turns the claims of an access token into authorities: each permission into a {@code SCOPE_} one, which is what
 * {@code @SecurityRequirement} declares, and each role into a {@code ROLE_} one, which the policies ask about. The
 * {@code scope} claim is ignored on purpose: it is what the client asked for, not what the person is allowed.
 *
 * @author Esteban Cristóbal Rodríguez
 */
class TokenAuthoritiesConverter
        implements Converter<Jwt, Collection<GrantedAuthority>> {

    @Override
    public Collection<GrantedAuthority> convert(final @NonNull Jwt jwt) {
        final List<GrantedAuthority> authorities = new ArrayList<>();
        add(authorities, "SCOPE_", jwt.getClaimAsStringList(TokenClaims.PERMISSIONS));
        add(authorities, "ROLE_", jwt.getClaimAsStringList(TokenClaims.ROLES));
        return authorities;
    }

    private static void add(
            final List<GrantedAuthority> authorities,
            final String prefix,
            final List<String> values
    ) {
        Objects.requireNonNullElse(values, List.<String>of())
                .forEach(value -> authorities.add(new SimpleGrantedAuthority(prefix + value)));
    }

}
