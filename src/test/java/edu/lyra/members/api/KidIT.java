package edu.lyra.members.api;

import java.io.IOException;
import java.util.Map;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KidIT
        extends BaseIT {

    private static final String USERNAME = "kid.parent@example.com";

    private static final String NAME_KEY      = "name";
    private static final String SURNAME_KEY   = "surname";
    private static final String BIRTHDATE_KEY = "birthdate";

    private static final String NAME_VALUE      = "Alicia";
    private static final String SURNAME_VALUE   = "Parent";
    private static final String BIRTHDATE_VALUE = "2020-06-15";

    @Test
    void testAddAndRetrieveKid()
            throws IOException {
        this.createParent();
        final String kidLocation = this.createKid();
        retrieveAndVerifyKid(kidLocation);
        this.verifyKidAppearsInParentScopedKidList();
    }

    private void createParent()
            throws IOException {
        this.createAs(USERNAME, "/parents", Map.of("name", "Kid", "surname", "Parent", "mail", USERNAME));
    }

    private String createKid()
            throws IOException {
        return this.createAs(USERNAME, "/kids",
                Map.of(NAME_KEY, NAME_VALUE, SURNAME_KEY, SURNAME_VALUE, BIRTHDATE_KEY, BIRTHDATE_VALUE));
    }

    private void retrieveAndVerifyKid(final String kidUrl)
            throws IOException {
        final JsonNode node = this.readAs(USERNAME, kidUrl);
        assertEquals(NAME_VALUE, node.get(NAME_KEY).asString());
        assertEquals(SURNAME_VALUE, node.get(SURNAME_KEY).asString());
        assertEquals(BIRTHDATE_VALUE, node.get(BIRTHDATE_KEY).asString());
    }

    private void verifyKidAppearsInParentScopedKidList()
            throws IOException {
        final JsonNode kids = this.readAs(USERNAME, BASE_URL + "/kids").path("_embedded").path("kids");
        assertEquals(1, kids.size());
        assertEquals(NAME_VALUE, kids.get(0).get(NAME_KEY).asString());
        assertEquals(SURNAME_VALUE, kids.get(0).get(SURNAME_KEY).asString());
    }

}
