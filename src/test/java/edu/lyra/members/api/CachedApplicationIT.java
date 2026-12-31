package edu.lyra.members.api;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import edu.lyra.members.api.environment.CachedApplication;
import edu.lyra.members.api.environment.TokenIssuer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The deliverable with its cache on: what only a native image gets wrong with Valkey (a request that never gets an
 * answer, a cached type it cannot read back) shows here and nowhere else.
 */
class CachedApplicationIT {

    private static TokenIssuer       issuer;
    private static CachedApplication application;

    @BeforeAll
    static void start() {
        issuer      = TokenIssuer.start();
        application = new CachedApplication(issuer);
    }

    @AfterAll
    static void stop() {
        application.close();
        issuer.close();
    }

    @Test
    void answersRepeatedReadsFromTheCacheAndShowsEveryWrite() {
        final ApiSession admin     = session(UUID.randomUUID(), "admin");
        final String     school    = admin.create("/schools", "{\"name\":\"Cached school\"}");
        final String     teacher   = admin.create("/teachers", person("Teacher"));
        admin.change("PUT", "/schools/" + school + "/teachers/" + teacher, null);
        final String     classroom = admin.create("/classrooms",
                                                  "{\"course\":1,\"group\":\"A\",\"school\":\"" + school + "\"}");
        admin.change("PUT", "/classrooms/" + classroom + "/teachers/" + teacher, null);
        final String     parent    = admin.create("/parents", person("Parent"));
        final String     kid       = session(UUID.fromString(parent)).create(
                "/kids", "{\"name\":\"Nora\",\"surname\":\"Gil\",\"birthdate\":\"2020-01-01\"}");
        admin.change("PUT", "/classrooms/" + classroom + "/kids/" + kid, null);
        final String     kids      = "/schools/" + school + "/classrooms/" + classroom + "/kids";

        // An entity, a collection, a list, a page with its count, and a query that joins: one of each kind of entry.
        List.of("/schools/" + school, "/classrooms/" + classroom + "/teachers", "/schools", "/kids?size=1", kids,
                "/parents/" + parent + "/kids", "/teachers/" + teacher + "/school")
            .forEach(path -> assertServedFromTheCache(admin, path));

        admin.change("PATCH", "/schools/" + school, "{\"name\":\"Renamed school\"}");
        assertThat(admin.read("/schools/" + school)).contains("Renamed school");
        admin.change("DELETE", "/classrooms/" + classroom + "/kids/" + kid, null);
        assertThat(admin.read(kids)).doesNotContain(kid);
        admin.change("DELETE", "/kids/" + kid, null);
        assertThat(admin.statusOf("/kids/" + kid)).isEqualTo(404);
        assertThat(application.logs()).doesNotContain(" ERROR ", "Exception");
    }

    private static void assertServedFromTheCache(final ApiSession caller, final String path) {
        final String first = caller.read(path);
        assertThat(application.statementsDuring(() -> assertThat(caller.read(path)).isEqualTo(first)))
                .as("statements to read %s again", path)
                .isZero();
    }

    private static ApiSession session(final UUID person, final String... roles) {
        return new ApiSession(application.baseUrl(), issuer.tokenOf(person, roles));
    }

    private static String person(final String surname) {
        return "{\"name\":\"Ana\",\"surname\":\"%s\",\"mail\":\"%s@example.com\"}"
                .formatted(surname, UUID.randomUUID());
    }

}
