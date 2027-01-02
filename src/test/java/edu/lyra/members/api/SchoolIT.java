package edu.lyra.members.api;

import java.io.IOException;
import java.util.Map;

import okhttp3.Request;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SchoolIT
        extends BaseIT {

    private static final String USERNAME = "school.admin@example.com";

    private static final String NAME_KEY = "name";

    private static final String NAME_VALUE = "Gloria Fuertes";

    @Test
    void testAddAndRetrieveSchool()
            throws IOException {
        final String location = this.createAs(USERNAME, "/schools", Map.of(NAME_KEY, NAME_VALUE));
        assertEquals(NAME_VALUE, this.readAs(USERNAME, location).get(NAME_KEY).asString());
    }

    @Test
    void testCreateAndDeleteSchool()
            throws IOException {
        final String location = this.createAs(USERNAME, "/schools", Map.of(NAME_KEY, "Montessori Norte"));
        this.assertStatusAs(204, USERNAME, new Request.Builder().url(location).delete());
        this.assertStatusAs(404, USERNAME, new Request.Builder().url(location));
    }

}
