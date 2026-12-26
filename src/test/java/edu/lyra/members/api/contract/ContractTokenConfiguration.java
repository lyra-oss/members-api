package edu.lyra.members.api.contract;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.config.security.TokenClaims;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import tools.jackson.databind.json.JsonMapper;

/**
 * Accepts one token, of an administrator with every permission, so the contract test needs no identity provider. Any
 * other token is refused, which the contract test checks too.
 */
@TestConfiguration(proxyBeanMethods = false)
class ContractTokenConfiguration {

    static final String TOKEN = "administrator";

    @Bean
    JwtDecoder jwtDecoder() {
        //@formatter:off
        final Jwt administrator = Jwt.withTokenValue(TOKEN).header("typ", "at+jwt")
                .claim(TokenClaims.ID, UUID.randomUUID().toString())
                .claim(TokenClaims.ROLES, List.of("admin"))
                .claim(TokenClaims.PERMISSIONS, permissions())
                .build();
        //@formatter:on
        return token -> {
            if(! TOKEN.equals(token)) {
                throw new BadJwtException("Only the contract test's own token is accepted");
            }
            return administrator;
        };
    }

    private static List<String> permissions() {
        return List.copyOf(new JsonMapper().readTree(Path.of("security", "permissions.json")).propertyNames());
    }

}
