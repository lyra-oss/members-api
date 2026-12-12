package edu.lyra.members.api;

import edu.lyra.members.api.environment.Auth0Tenant;
import edu.lyra.members.api.environment.IntegrationTestEnvironment;
import okhttp3.OkHttpClient;
import tools.jackson.databind.ObjectMapper;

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

}
