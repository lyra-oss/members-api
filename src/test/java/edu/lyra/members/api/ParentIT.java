package edu.lyra.members.api;

import java.io.IOException;
import java.util.Map;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ParentIT
        extends BaseIT {

    private static final String USERNAME = "test.user@example.com";

    private static final String NAME_KEY    = "name";
    private static final String SURNAME_KEY = "surname";
    private static final String MAIL_KEY    = "mail";

    private static final String NAME_VALUE    = "Jane";
    private static final String SURNAME_VALUE = "Doe";
    private static final String MAIL_VALUE    = "jane.doe@example.com";

    @Test
    void testAddAndRetrieveParent()
            throws IOException {
        final String location = this.createAs(USERNAME, "/parents",
                Map.of(NAME_KEY, NAME_VALUE, SURNAME_KEY, SURNAME_VALUE, MAIL_KEY, MAIL_VALUE));
        final JsonNode node = this.readAs(USERNAME, location);
        assertEquals(NAME_VALUE, node.get(NAME_KEY).asString());
        assertEquals(SURNAME_VALUE, node.get(SURNAME_KEY).asString());
        assertEquals(MAIL_VALUE, node.get(MAIL_KEY).asString());
    }

}
