package edu.lyra.members.api.config.security;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenAuthoritiesConverterTest {

    private final TokenAuthoritiesConverter converter = new TokenAuthoritiesConverter();

    @Test
    void mapsPermissionsToScopesAndRolesToRoles() {
        final Jwt jwt = token(Map.of(TokenClaims.PERMISSIONS, List.of("parents.read", "kids.read"),
                                     TokenClaims.ROLES, List.of("parent")));
        assertEquals(List.of("SCOPE_parents.read", "SCOPE_kids.read", "ROLE_parent"), this.authoritiesOf(jwt));
    }

    @Test
    void ignoresTheScopesTheClientAskedFor() {
        assertTrue(this.authoritiesOf(token(Map.of("scope", "parents.read"))).isEmpty());
    }

    private static Jwt token(final Map<String, Object> claims) {
        return Jwt.withTokenValue("token").header("alg", "none").claims(all -> all.putAll(claims)).build();
    }

    private List<String> authoritiesOf(final Jwt jwt) {
        return this.converter.convert(jwt).stream().map(GrantedAuthority::getAuthority).toList();
    }

}
