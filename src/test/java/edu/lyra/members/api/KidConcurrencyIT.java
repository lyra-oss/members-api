package edu.lyra.members.api;

import java.time.LocalDate;
import java.util.UUID;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.kid.application.CreateKidCommand;
import edu.lyra.members.api.kid.exceptions.ClassroomHasKidsException;
import edu.lyra.members.api.kid.exceptions.ParentHasKidsException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;

/**
 * Cross-module references have no foreign keys, so each link and each removal lock the same row. These tests hold a
 * link's transaction open and check that the removal waits for it and then refuses, against a real PostgreSQL.
 */
@Testcontainers
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import(TestJwtDecoderConfiguration.class)
class KidConcurrencyIT
        extends AbstractConcurrencyIT {

    @Test
    void aParentRoleIsNotRemovedFromUnderAKidBeingRegistered()
            throws Exception {
        final UUID             parent = this.anAdultWhoIs(true, false);
        final CreateKidCommand kid    = new CreateKidCommand("Alicia", "Ibáñez", LocalDate.of(2019, 12, 12));
        this.assertWaitsAndThenFails(() -> this.kidCommands.create(kid), parent, "parent",
                                     () -> this.adultCommands.revokeParentRole(parent), ParentHasKidsException.class);
    }

    @Test
    void aClassroomIsNotDeletedFromUnderAKidBeingEnrolled()
            throws Exception {
        final UUID parent = this.anAdultWhoIs(true, false);
        authenticateAs(parent, "parent");
        final UUID kid =
                this.kidCommands.create(new CreateKidCommand("Bruno", "Ibáñez", LocalDate.of(2018, 5, 20))).id();
        authenticateAs(ADMIN, "admin");
        final UUID classroom = this.aClassroomAt(this.aSchool());
        this.assertWaitsAndThenFails(() -> this.kidAssociationsCommands.enroll(classroom, kid), ADMIN, "admin",
                                     () -> this.classroomCommands.delete(classroom), ClassroomHasKidsException.class);
    }

}
