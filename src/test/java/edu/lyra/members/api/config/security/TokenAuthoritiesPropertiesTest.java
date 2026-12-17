package edu.lyra.members.api.config.security;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Proves that the authorities properties in {@code application.properties} turn a token's permissions and roles into
 * {@code SCOPE_} and {@code ROLE_} authorities, and nothing else.
 */
@Tag("spring")
class TokenAuthoritiesPropertiesTest {

    @Test
    void mapsPermissionsToScopesAndRolesToRoles() {
        final Jwt jwt = token().claim(TokenClaims.PERMISSIONS, List.of("parents.read", "kids.read"))
                               .claim(TokenClaims.ROLES, List.of("parent")).build();

        assertThat(this.authoritiesOf(jwt)).containsExactly("SCOPE_parents.read", "SCOPE_kids.read", "ROLE_parent");
    }

    @Test
    void ignoresTheScopesTheClientAskedFor() {
        assertThat(this.authoritiesOf(token().claim("scope", "parents.read").build())).isEmpty();
    }

    private static Jwt.Builder token() {
        return Jwt.withTokenValue("token").header("alg", "none");
    }

    /** Spring Security adds its own {@code FACTOR_BEARER} authority, which is not the token's business. */
    private List<String> authoritiesOf(final Jwt jwt) {
        final List<String> result = new ArrayList<>();
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withConfiguration(AutoConfigurations.of(OAuth2ResourceServerAutoConfiguration.class))
                .withBean(JwtDecoder.class, () -> mock(JwtDecoder.class))
                .run(context -> context.getBean(JwtAuthenticationConverter.class).convert(jwt).getAuthorities()
                                       .stream().map(GrantedAuthority::getAuthority)
                                       .filter(name -> !name.startsWith("FACTOR_")).forEach(result::add));
        return result;
    }

}
