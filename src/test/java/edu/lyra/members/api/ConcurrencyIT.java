package edu.lyra.members.api;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import edu.lyra.members.api.adult.application.AdultService;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.kid.application.CreateKidCommand;
import edu.lyra.members.api.kid.application.KidAssociationsService;
import edu.lyra.members.api.kid.application.KidService;
import edu.lyra.members.api.kid.exceptions.ClassroomHasKidsException;
import edu.lyra.members.api.kid.exceptions.ParentHasKidsException;
import edu.lyra.members.api.school.application.ClassroomService;
import edu.lyra.members.api.school.application.ClassroomStaffService;
import edu.lyra.members.api.school.application.CreateClassroomCommand;
import edu.lyra.members.api.school.application.SchoolCommand;
import edu.lyra.members.api.school.application.SchoolService;
import edu.lyra.members.api.school.application.SchoolStaffService;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToClassroomException;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToSchoolException;
import edu.lyra.members.api.school.exceptions.TeacherIsDirectorException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Cross-module references have no foreign keys, so each link and each removal lock the same row. These tests hold a
 * link's transaction open and check that the removal waits for it and then refuses, against a real PostgreSQL.
 */
@Testcontainers
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import(TestJwtDecoderConfiguration.class)
class ConcurrencyIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.1");

    private static final UUID ADMIN = UUID.randomUUID();

    @Autowired
    private AdultRepository           adultRepository;
    @Autowired
    private AdultService              adultService;
    @Autowired
    private SchoolService              schoolService;
    @Autowired
    private SchoolStaffService         schoolStaffService;
    @Autowired
    private ClassroomService           classroomService;
    @Autowired
    private ClassroomStaffService      classroomStaffService;
    @Autowired
    private KidService                 kidService;
    @Autowired
    private KidAssociationsService     kidAssociationsService;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    @BeforeEach
    void authenticate() {
        authenticateAs(ADMIN, "admin");
    }

    @AfterEach
    void tearDown() {
        this.executor.shutdownNow();
        SecurityContextHolder.clearContext();
    }

    @Test
    void aTeacherRoleIsNotRemovedFromUnderASchoolAssignmentBeingMade()
            throws Exception {
        final UUID teacher = this.anAdultWhoIs(false, true);
        final UUID school  = this.aSchool();
        this.assertWaitsAndThenFails(() -> this.schoolStaffService.assignTeacher(school, teacher), ADMIN, "admin",
                                     () -> this.adultService.revokeTeacherRole(teacher),
                                     TeacherAssignedToSchoolException.class);
    }

    private UUID anAdultWhoIs(final boolean parent, final boolean teacher) {
        final UUID id = UUID.randomUUID();
        this.adultRepository.save(Adult.builder().id(id).name("Marta").surname("Ibáñez")
                                         .mail(id + "@example.com").parent(parent).teacher(teacher).build());
        return id;
    }

    private UUID aSchool() {
        return this.schoolService.create(new SchoolCommand("Gloria Fuertes")).id();
    }

    /**
     * Runs {@code link} in a transaction that is held open, starts {@code removal}, checks that it is still waiting,
     * and then lets the link commit.
     */
    private void assertWaitsAndThenFails(
            final Runnable link,
            final UUID linker,
            final String linkerRole,
            final Runnable removal,
            final Class<? extends Throwable> refusal
    )
            throws Exception {
        final CountDownLatch linked  = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final Future<?>      linking = this.executor.submit(() -> {
            authenticateAs(linker, linkerRole);
            new TransactionTemplate(this.transactionManager).executeWithoutResult(_ -> {
                link.run();
                linked.countDown();
                await(release);
            });
        });
        if(! linked.await(10, TimeUnit.SECONDS)) {
            linking.get(1, TimeUnit.SECONDS);
        }
        final Future<?> removing = this.executor.submit(() -> {
            authenticateAs(ADMIN, "admin");
            removal.run();
        });
        assertThrows(TimeoutException.class, () -> removing.get(1, TimeUnit.SECONDS),
                     "the removal must wait for the link being made");
        release.countDown();
        linking.get(10, TimeUnit.SECONDS);
        final ExecutionException failure =
                assertThrows(ExecutionException.class, () -> removing.get(10, TimeUnit.SECONDS));
        assertInstanceOf(refusal, failure.getCause());
    }

    private static void await(final CountDownLatch latch) {
        try {
            if(! latch.await(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException("never released");
            }
        } catch(final InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrupted);
        }
    }

    @Test
    void aTeacherDoesNotLeaveASchoolFromUnderAClassroomAssignmentBeingMade()
            throws Exception {
        final UUID teacher = this.anAdultWhoIs(false, true);
        final UUID school  = this.aSchool();
        this.schoolStaffService.assignTeacher(school, teacher);
        final UUID classroom = this.aClassroomAt(school);
        this.assertWaitsAndThenFails(() -> this.classroomStaffService.addTeacher(classroom, teacher), ADMIN, "admin",
                                     () -> this.schoolStaffService.unassignTeacher(school, teacher),
                                     TeacherAssignedToClassroomException.class);
    }

    private UUID aClassroomAt(final UUID school) {
        return this.classroomService.create(new CreateClassroomCommand(1, "A", school, null)).id();
    }

    @Test
    void aParentRoleIsNotRemovedFromUnderAKidBeingRegistered()
            throws Exception {
        final UUID             parent = this.anAdultWhoIs(true, false);
        final CreateKidCommand kid    = new CreateKidCommand("Alicia", "Ibáñez", LocalDate.of(2019, 12, 12));
        this.assertWaitsAndThenFails(() -> this.kidService.create(kid), parent, "parent",
                                     () -> this.adultService.revokeParentRole(parent), ParentHasKidsException.class);
    }

    @Test
    void aClassroomIsNotDeletedFromUnderAKidBeingEnrolled()
            throws Exception {
        final UUID parent = this.anAdultWhoIs(true, false);
        authenticateAs(parent, "parent");
        final UUID kid =
                this.kidService.create(new CreateKidCommand("Bruno", "Ibáñez", LocalDate.of(2018, 5, 20))).id();
        authenticateAs(ADMIN, "admin");
        final UUID classroom = this.aClassroomAt(this.aSchool());
        this.assertWaitsAndThenFails(() -> this.kidAssociationsService.enroll(classroom, kid), ADMIN, "admin",
                                     () -> this.classroomService.delete(classroom), ClassroomHasKidsException.class);
    }

    @Test
    void aTeacherDoesNotLeaveASchoolFromUnderTheirAppointmentAsDirector()
            throws Exception {
        final UUID teacher = this.anAdultWhoIs(false, true);
        final UUID school  = this.aSchool();
        this.schoolStaffService.assignTeacher(school, teacher);
        this.assertWaitsAndThenFails(() -> this.schoolStaffService.appointDirector(school, teacher), ADMIN, "admin",
                                     () -> this.schoolStaffService.unassignTeacher(school, teacher),
                                     TeacherIsDirectorException.class);
    }

}
