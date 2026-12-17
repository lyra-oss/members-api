package edu.lyra.members.api;

import java.io.IOException;

import okhttp3.Request;
import okhttp3.Response;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The bare minimum needed to verify that the deployed application and the identity provider agree: that a real token's
 * permissions and roles become authorities, and that anything else is turned away. Which permission each endpoint
 * requires is unit-tested; only the wiring itself needs a real identity provider.
 *
 * @author Esteban Cristóbal Rodríguez
 */
class Auth0WiringIT
        extends BaseIT {

    private static final String PARENT = "kid.parent@example.com";

    @Test
    void aRoleGrantsItsPermissions()
            throws IOException {
        this.assertStatus(200, "/kids", this.getToken(PARENT));
    }

    @Test
    void aRoleGrantsNothingElse()
            throws IOException {
        this.assertStatus(403, "/adults", this.getToken(PARENT));
    }

    @Test
    void aTokenFromAnywhereElseIsRejected()
            throws IOException {
        this.assertStatus(401, "/kids", "not.a.token");
    }

    // On failure, the header says why the token was turned away.
    private void assertStatus(final int expected, final String path, final String token)
            throws IOException {
        final Request request =
                new Request.Builder().url(BASE_URL + path).addHeader("Authorization", "Bearer " + token).build();
        try(Response response = this.http.newCall(request).execute()) {
            assertEquals(expected, response.code(), "WWW-Authenticate: " + response.header("WWW-Authenticate"));
        }
    }

}
