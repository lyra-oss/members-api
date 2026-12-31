package edu.lyra.members.api.environment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.testcontainers.Testcontainers;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;

import edu.lyra.members.api.config.security.Permission;
import edu.lyra.members.api.config.security.TokenClaims;

/**
 * An authorization server of a test's own, for one that needs no login: it serves the metadata and the key the
 * application asks an issuer for, to containers, and signs the tokens of whoever the test says.
 */
public final class TokenIssuer
        implements AutoCloseable {

    private final HttpServer server;
    private final RSAKey     key;
    private final String     url;

    private TokenIssuer(final HttpServer server, final RSAKey key) {
        this.server = server;
        this.key    = key;
        this.url    = "http://host.testcontainers.internal:" + server.getAddress().getPort() + '/';
    }

    public static TokenIssuer start() {
        try {
            final TokenIssuer issuer = new TokenIssuer(HttpServer.create(new InetSocketAddress(0), 0),
                                                       new RSAKeyGenerator(2048).keyID("test").generate());
            issuer.serve();
            Testcontainers.exposeHostPorts(issuer.server.getAddress().getPort());
            return issuer;
        } catch(final IOException failed) {
            throw new UncheckedIOException(failed);
        } catch(final JOSEException failed) {
            throw new IllegalStateException("No key to sign tokens with", failed);
        }
    }

    public String url() {
        return this.url;
    }

    /** A token of {@code person}, with every permission: what a request may do is then up to the person's roles. */
    public String tokenOf(final UUID person, final String... roles) {
        final var claims = new JWTClaimsSet.Builder()
                .issuer(this.url).subject("test|" + person).audience("https://api.lyra.edu/members")
                .expirationTime(Date.from(Instant.now().plusSeconds(3600)))
                .claim(TokenClaims.ID, person.toString())
                .claim(TokenClaims.ROLES, List.of(roles))
                .claim(TokenClaims.PERMISSIONS, Stream.of(Permission.values()).map(Permission::scope).toList())
                .build();
        final var token  = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).type(new JOSEObjectType("at+jwt"))
                                                                                  .keyID(this.key.getKeyID()).build(),
                                         claims);
        try {
            token.sign(new RSASSASigner(this.key));
        } catch(final JOSEException failed) {
            throw new IllegalStateException("The token cannot be signed", failed);
        }
        return token.serialize();
    }

    private void serve() {
        final String metadata = """
                {"issuer":"%1$s","jwks_uri":"%1$sjwks","authorization_endpoint":"%1$sa","token_endpoint":"%1$st",
                 "response_types_supported":["code"],"subject_types_supported":["public"],
                 "id_token_signing_alg_values_supported":["RS256"]}""".formatted(this.url);
        final String keys     = new JWKSet(this.key.toPublicJWK()).toString();
        this.server.createContext("/", exchange -> {
            final byte[] body = (exchange.getRequestURI().getPath().endsWith("jwks") ? keys : metadata)
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try(var response = exchange.getResponseBody()) {
                response.write(body);
            }
        });
        this.server.start();
    }

    @Override
    public void close() {
        this.server.stop(0);
    }

}
