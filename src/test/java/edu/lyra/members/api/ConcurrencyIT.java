package edu.lyra.members.api;

import java.util.UUID;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToClassroomException;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToSchoolException;
import edu.lyra.members.api.school.exceptions.TeacherIsDirectorException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Cross-module references have no foreign keys, so each link and each removal lock the same row. These tests hold a
 * link's transaction open and check that the removal waits for it and then refuses, against a real PostgreSQL.
 */
@Testcontainers
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import(TestJwtDecoderConfiguration.class)
class ConcurrencyIT
        extends AbstractConcurrencyIT {

    @Test
    void aTeacherRoleIsNotRemovedFromUnderASchoolAssignmentBeingMade()
            throws Exception {
        final UUID teacher = this.anAdultWhoIs(false, true);
        final UUID school  = this.aSchool();
        this.assertWaitsAndThenFails(() -> this.schoolStaffCommands.assignTeacher(school, teacher), ADMIN, "admin",
                                     () -> this.adultCommands.revokeTeacherRole(teacher),
                                     TeacherAssignedToSchoolException.class);
    }

    @Test
    void aTeacherDoesNotLeaveASchoolFromUnderAClassroomAssignmentBeingMade()
            throws Exception {
        final UUID teacher = this.anAdultWhoIs(false, true);
        final UUID school  = this.aSchool();
        this.schoolStaffCommands.assignTeacher(school, teacher);
        final UUID classroom = this.aClassroomAt(school);
        this.assertWaitsAndThenFails(() -> this.classroomStaffCommands.addTeacher(classroom, teacher), ADMIN, "admin",
                                     () -> this.schoolStaffCommands.unassignTeacher(school, teacher),
                                     TeacherAssignedToClassroomException.class);
    }

    @Test
    void aTeacherDoesNotLeaveASchoolFromUnderTheirAppointmentAsDirector()
            throws Exception {
        final UUID teacher = this.anAdultWhoIs(false, true);
        final UUID school  = this.aSchool();
        this.schoolStaffCommands.assignTeacher(school, teacher);
        this.assertWaitsAndThenFails(() -> this.schoolStaffCommands.appointDirector(school, teacher), ADMIN, "admin",
                                     () -> this.schoolStaffCommands.unassignTeacher(school, teacher),
                                     TeacherIsDirectorException.class);
    }

}
