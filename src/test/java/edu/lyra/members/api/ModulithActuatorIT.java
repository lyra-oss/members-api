package edu.lyra.members.api;

import java.io.IOException;

import okhttp3.Request;
import okhttp3.Response;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Spring Modulith analyses the modules at runtime on a JVM, which a native image cannot do, so the endpoint is checked
 * against the running image and not only in a test context.
 */
class ModulithActuatorIT
        extends BaseIT {

    @Test
    void testTheModulesAreDescribed()
            throws IOException {
        final String  token   = this.getToken("school.admin@example.com", "schools.read");
        final Request request = new Request.Builder().url(BASE_URL + "/actuator/modulith")
                                                     .addHeader("Authorization", "Bearer " + token).build();
        try(Response response = this.http.newCall(request).execute()) {
            assertEquals(200, response.code());
            assertTrue(this.json.readTree(response.body().string()).has("kid"));
        }
    }

}
