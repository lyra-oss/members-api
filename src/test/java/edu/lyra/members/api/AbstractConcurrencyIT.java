package edu.lyra.members.api;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import edu.lyra.members.api.adult.application.AdultCommandService;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.kid.application.KidAssociationsCommandService;
import edu.lyra.members.api.kid.application.KidCommandService;
import edu.lyra.members.api.school.application.ClassroomCommandService;
import edu.lyra.members.api.school.application.ClassroomStaffCommandService;
import edu.lyra.members.api.school.application.CreateClassroomCommand;
import edu.lyra.members.api.school.application.SchoolCommand;
import edu.lyra.members.api.school.application.SchoolCommandService;
import edu.lyra.members.api.school.application.SchoolStaffCommandService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Cross-module references have no foreign keys, so each link and each removal lock the same row. These tests hold a
 * link's transaction open and check that the removal waits for it and then refuses, against a real PostgreSQL.
 */
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import(TestJwtDecoderConfiguration.class)
abstract class AbstractConcurrencyIT {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.1");

    // One container for every subclass: Spring caches the context, whose connection points at it, between classes.
    static {
        POSTGRES.start();
    }

    static final UUID ADMIN = UUID.randomUUID();

    @Autowired
    AdultRepository adultRepository;
    @Autowired
    AdultCommandService adultCommands;

    @Autowired
    SchoolCommandService schoolCommands;
    @Autowired
    SchoolStaffCommandService schoolStaffCommands;

    @Autowired
    ClassroomCommandService classroomCommands;
    @Autowired
    ClassroomStaffCommandService classroomStaffCommands;

    @Autowired
    KidCommandService kidCommands;
    @Autowired
    KidAssociationsCommandService kidAssociationsCommands;

    @Autowired
    PlatformTransactionManager transactionManager;

    final ExecutorService executor = Executors.newFixedThreadPool(2);

    @BeforeEach
    void authenticate() {
        authenticateAs(ADMIN, "admin");
    }

    @AfterEach
    void tearDown() {
        this.executor.shutdownNow();
        SecurityContextHolder.clearContext();
    }

    UUID anAdultWhoIs(final boolean parent, final boolean teacher) {
        final UUID id = UUID.randomUUID();
        this.adultRepository.save(Adult.builder().id(id).name("Marta").surname("Ibáñez")
                                         .mail(id + "@example.com").parent(parent).teacher(teacher).build());
        return id;
    }

    UUID aSchool() {
        return this.schoolCommands.create(new SchoolCommand("Gloria Fuertes")).id();
    }

    /**
     * Runs {@code link} in a transaction that is held open, starts {@code removal}, checks that it is still waiting,
     * and then lets the link commit.
     */
    void assertWaitsAndThenFails(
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

    static void await(final CountDownLatch latch) {
        try {
            if(! latch.await(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException("never released");
            }
        } catch(final InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrupted);
        }
    }

    UUID aClassroomAt(final UUID school) {
        return this.classroomCommands.create(new CreateClassroomCommand(1, "A", school, null)).id();
    }

}
