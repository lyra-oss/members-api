package edu.lyra.members.api.contract;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.config.security.TokenClaims;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

/**
 * What the contract test needs beside the application: a database, and a token of an administrator with every
 * permission, so that it needs no identity provider. Any other token is refused, which the contract test checks too.
 *
 * <p>The database is a bean so that it stops after the application, which waits half a minute for one that has gone.
 */
@TestConfiguration(proxyBeanMethods = false)
class ContractConfiguration {

    static final String TOKEN = "administrator";

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:18.1");
    }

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
