package edu.lyra.members.api.config.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccessTokenTypeConfigurationTest {

    private final AccessTokenTypeConfiguration configuration = new AccessTokenTypeConfiguration();

    @Test
    void acceptsAnRfc9068AccessToken() {
        assertTrue(this.validate("at+jwt"));
    }

    @Test
    void stillAcceptsAPlainJwt() {
        assertTrue(this.validate("JWT"));
    }

    @Test
    void refusesAnyOtherType() {
        assertFalse(this.validate("id_token+jwt"));
    }

    private boolean validate(final String type) {
        //@formatter:off
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "RS256").header("typ", type)
                           .claim("sub", "x").build();
        //@formatter:on
        return ! this.configuration.accessTokenTypeValidator().validate(jwt).hasErrors();
    }

}
