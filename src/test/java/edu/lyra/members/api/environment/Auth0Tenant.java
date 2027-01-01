package edu.lyra.members.api.environment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import lombok.experimental.UtilityClass;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * The Auth0 development tenant the black-box tests authenticate against, as {@code infra/auth0} provisions it. Where
 * it is and what it is called are public and fixed here; the test client's id and the test users' passwords, both
 * outputs of the tenant's Terraform Stack, come from the environment.
 */
@UtilityClass
public class Auth0Tenant {

    public static final String ISSUER    = "https://dev-ukjpr4q6tsnlrp5h.us.auth0.com/";
    public static final String TOKEN_URL = ISSUER + "oauth/token";
    public static final String AUDIENCE  = "https://api.lyra.edu/members";

    // A token is used again only while it has at least this long left, so one never expires mid-request.
    private static final Duration MARGIN = Duration.ofMinutes(5);

    // Auth0 limits how often a person may log in, so each one does it once per token, not once per call.
    private static final Map<String, Token> TOKENS = new ConcurrentHashMap<>();

    private record Token(String value, Instant expiresAt) {

        boolean isUsableAt(final Instant now) {
            return now.plus(MARGIN).isBefore(this.expiresAt);
        }

    }

    public static String clientId() {
        return required("AUTH0_TEST_CLIENT_ID");
    }

    /**
     * The password of one of the tenant's test users, which each have their own.
     *
     * @param username the user's e-mail address
     *
     * @return the password
     */
    public static String password(final String username) {
        final String   passwords = required("AUTH0_TEST_USER_PASSWORDS");
        final JsonNode password  = new ObjectMapper().readTree(passwords).get(username);
        if(password == null) {
            throw new IllegalStateException("AUTH0_TEST_USER_PASSWORDS holds no password for " + username);
        }
        return password.asString();
    }

    /**
     * An access token for one of the tenant's test users, carrying the permissions of their role.
     *
     * @param username the user's e-mail address
     *
     * @return the token, logging in again if the last one is about to expire
     */
    public static String tokenOf(final String username) {
        return TOKENS.compute(username, (user, last) -> isUsable(last) ? last : logIn(user)).value();
    }

    private static boolean isUsable(final Token token) {
        return token != null && token.isUsableAt(Instant.now());
    }

    private static Token logIn(final String username) {
        //@formatter:off
        final FormBody body = new FormBody.Builder().add("grant_type", "password")
                                                    .add("client_id", clientId())
                                                    .add("audience", AUDIENCE)
                                                    .add("username", username)
                                                    .add("password", password(username))
                                                    .build();
        //@formatter:on
        final Request request = new Request.Builder().url(TOKEN_URL).post(body).build();
        try(Response response = new OkHttpClient().newCall(request).execute()) {
            final String answer = response.body().string();
            if(! response.isSuccessful()) {
                throw new IllegalStateException(
                        "Auth0 refused to log %s in (%d): %s".formatted(username, response.code(), answer));
            }
            final JsonNode token = new ObjectMapper().readTree(answer);
            return new Token(token.get("access_token").asString(),
                             Instant.now().plusSeconds(token.get("expires_in").asLong()));
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String required(final String variable) {
        final String value = System.getenv(variable);
        if(value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Set %s to run the tests that need Auth0 (see the README)".formatted(variable));
        }
        return value;
    }

}
