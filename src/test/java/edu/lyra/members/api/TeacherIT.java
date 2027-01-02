package edu.lyra.members.api;

import java.io.IOException;
import java.util.Map;

import okhttp3.Request;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import static okhttp3.RequestBody.create;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TeacherIT
        extends BaseIT {

    private static final String SCHOOL_ADMIN_USERNAME = "school.admin@example.com";
    private static final String TEACHER_USERNAME = "teacher.account@example.com";

    private static final String NAME_KEY    = "name";
    private static final String SURNAME_KEY = "surname";
    private static final String MAIL_KEY    = "mail";

    private static final String NAME_VALUE    = "Marta";
    private static final String SURNAME_VALUE = "Ibáñez";
    private static final String MAIL_VALUE    = TEACHER_USERNAME;

    @Test
    void testAddAndRetrieveTeacher()
            throws IOException {
        final String schoolLocation =
                this.createAs(SCHOOL_ADMIN_USERNAME, "/schools", Map.of(NAME_KEY, "Gloria Fuertes"));
        final String location = this.createAs(TEACHER_USERNAME, "/teachers",
                Map.of(NAME_KEY, NAME_VALUE, SURNAME_KEY, SURNAME_VALUE, MAIL_KEY, MAIL_VALUE));
        final JsonNode node = this.readAs(TEACHER_USERNAME, location);
        assertEquals(NAME_VALUE, node.get(NAME_KEY).asString());
        assertEquals(SURNAME_VALUE, node.get(SURNAME_KEY).asString());
        assertEquals(MAIL_VALUE, node.get(MAIL_KEY).asString());
        this.joinSchoolAndCheckTheStaff(schoolLocation, location.substring(location.lastIndexOf('/') + 1));
    }

    private void joinSchoolAndCheckTheStaff(final String schoolLocation, final String teacherId)
            throws IOException {
        final String staffUrl = schoolLocation + "/teachers";
        this.assertStatusAs(204, TEACHER_USERNAME,
                            new Request.Builder().url(staffUrl + "/" + teacherId).put(create("", null)));
        final JsonNode staff = this.readAs(TEACHER_USERNAME, staffUrl).path("_embedded").path("teachers");
        assertEquals(MAIL_VALUE, staff.get(0).get(MAIL_KEY).asString());
    }

}
