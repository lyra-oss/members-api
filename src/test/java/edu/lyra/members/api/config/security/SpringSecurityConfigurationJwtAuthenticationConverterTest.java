package edu.lyra.members.api.config.security;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.assertj.core.api.Assertions.assertThat;

class SpringSecurityConfigurationJwtAuthenticationConverterTest {

    @Test
    void authenticatesWithTheTokensPermissionsAndRoles() {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                           .claim(TokenClaims.PERMISSIONS, List.of("parents.read"))
                           .claim(TokenClaims.ROLES, List.of("admin"))
                           .build();

        final var authentication = new SpringSecurityConfiguration().jwtAuthenticationConverter().convert(jwt);

        assertThat(authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority))
                .contains("SCOPE_parents.read", "ROLE_admin");
    }

}
