package edu.lyra.members.api.environment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import tools.jackson.databind.ObjectMapper;

/**
 * The Auth0 development tenant the black-box tests authenticate against, as {@code infra/auth0} provisions it. Where it
 * is and what it is called are public and fixed here; the test client's id and the test users' password, both outputs of the
 * tenant's Terraform workspace, come from the environment.
 */
public final class Auth0Tenant {

    public static final String ISSUER    = "https://dev-ukjpr4q6tsnlrp5h.us.auth0.com/";
    public static final String TOKEN_URL = ISSUER + "oauth/token";
    public static final String AUDIENCE  = "https://api.lyra.edu/members";

    // Auth0 limits how often a person may log in, so each one does it once per run.
    private static final Map<String, String> TOKENS = new ConcurrentHashMap<>();

    private Auth0Tenant() {}

    public static String clientId() {
        return required("AUTH0_TEST_CLIENT_ID");
    }

    public static String password() {
        return required("AUTH0_TEST_USER_PASSWORD");
    }

    /**
     * An access token for one of the tenant's test users, carrying the permissions of their role.
     *
     * @param username the user's e-mail address
     *
     * @return the token
     */
    public static String tokenOf(final String username) {
        return TOKENS.computeIfAbsent(username, Auth0Tenant::logIn);
    }

    private static String logIn(final String username) {
        //@formatter:off
        final FormBody body = new FormBody.Builder().add("grant_type", "password")
                                                    .add("client_id", clientId())
                                                    .add("audience", AUDIENCE)
                                                    .add("username", username)
                                                    .add("password", password())
                                                    .build();
        //@formatter:on
        final Request request = new Request.Builder().url(TOKEN_URL).post(body).build();
        try(Response response = new OkHttpClient().newCall(request).execute()) {
            final String answer = response.body().string();
            if(! response.isSuccessful()) {
                throw new IllegalStateException(
                        "Auth0 refused to log %s in (%d): %s".formatted(username, response.code(), answer));
            }
            return new ObjectMapper().readTree(answer).get("access_token").asString();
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
