package edu.lyra.members.api;

import java.io.IOException;
import java.util.Map;

import edu.lyra.members.api.environment.Auth0Tenant;
import edu.lyra.members.api.environment.IntegrationTestEnvironment;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static okhttp3.MediaType.get;
import static okhttp3.RequestBody.create;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Base class for the black-box {@code *IT} suite: every subclass talks HTTP to
 * {@link IntegrationTestEnvironment#APPLICATION}, the application under test running as its own container, the same way
 * any real client would.
 *
 * @author Esteban Cristóbal Rodríguez
 */
abstract class BaseIT {

    protected static final String BASE_URL = IntegrationTestEnvironment.APPLICATION.baseUrl();

    protected final OkHttpClient http = new OkHttpClient();
    protected final ObjectMapper json = new ObjectMapper();

    protected String getToken(final String username) {
        return Auth0Tenant.tokenOf(username);
    }

    // Creates something as the user, and returns the URL that the answer says it is at.
    protected String createAs(final String username, final String path, final Map<String, String> body)
            throws IOException {
        final String        content = this.json.writeValueAsString(body);
        final Request.Builder request =
                new Request.Builder().url(BASE_URL + path).post(create(content, get("application/json")));
        try(Response response = this.sendAs(username, request)) {
            assertEquals(201, response.code());
            final String location = response.header("Location");
            assertNotNull(location);
            return location;
        }
    }

    protected JsonNode readAs(final String username, final String url)
            throws IOException {
        try(Response response = this.sendAs(username, new Request.Builder().url(url))) {
            assertEquals(200, response.code());
            return this.json.readTree(response.body().string());
        }
    }

    protected void assertStatusAs(final int expected, final String username, final Request.Builder request)
            throws IOException {
        try(Response response = this.sendAs(username, request)) {
            assertEquals(expected, response.code());
        }
    }

    private Response sendAs(final String username, final Request.Builder request)
            throws IOException {
        return this.http.newCall(request.addHeader("Authorization", "Bearer " + this.getToken(username)).build())
                        .execute();
    }

}
