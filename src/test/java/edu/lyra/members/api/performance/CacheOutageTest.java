package edu.lyra.members.api.performance;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.config.web.ApiBasePath;
import jakarta.persistence.EntityManagerFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A Valkey that stops answering, as one behind a broken network does: the requests after the first ones must not wait
 * for it, and once it answers again the cache is used again.
 */
@AutoConfigureMockMvc
@SpringBootTest(properties = { "members.cache.enabled=true",
                               "spring.jpa.properties.hibernate.generate_statistics=true" })
@Import({ TestJwtDecoderConfiguration.class, StatementCountSeed.class })
@EnabledIf("edu.lyra.members.api.performance.ValkeyFixture#dockerIsHereOrThisIsCi")
@Tag("spring")
class CacheOutageTest {

    // Its own: the test freezes it, and the other tests share theirs.
    private static final GenericContainer<?> VALKEY =
            new GenericContainer<>(ValkeyFixture.IMAGE).withExposedPorts(6379);
    // A request that still asks a hanging Valkey for something waits for it for more than this.
    private static final Duration            QUICK  = Duration.ofMillis(500);

    @Autowired private MockMvc              mvc;
    @Autowired private ApiBasePath          apiBasePath;
    @Autowired private EntityManagerFactory factory;
    @Autowired private StatementCountSeed   seed;

    @DynamicPropertySource
    static void valkey(final DynamicPropertyRegistry registry) {
        registry.add("members.cache.address", () -> {
            VALKEY.start();
            return "redis://" + VALKEY.getHost() + ':' + VALKEY.getMappedPort(6379);
        });
    }

    @AfterAll
    static void stop() {
        VALKEY.stop();
    }

    @Test
    void stopsWaitingForAValkeyThatHangsAndUsesItAgainOnceItAnswers()
            throws Exception {
        final Map<String, UUID> ids = this.seed.store();
        this.read(ids);
        assertThat(this.statementsToRead(ids)).isZero();

        final var docker = DockerClientFactory.instance().client();
        docker.pauseContainerCmd(VALKEY.getContainerId()).exec();
        try {
            // The first requests meet the silence, and what they learn spares the rest.
            for(int request = 0; request < 3; request++) {
                this.read(ids);
            }
            assertThat(IntStream.range(0, 5).mapToObj(_ -> this.timeToRead(ids)).min(Duration::compareTo))
                    .hasValueSatisfying(fastest -> assertThat(fastest).isLessThan(QUICK));
        } finally {
            docker.unpauseContainerCmd(VALKEY.getContainerId()).exec();
        }

        this.awaitTheCache();
    }

    private void awaitTheCache()
            throws Exception {
        final long end = System.nanoTime() + Duration.ofMinutes(1).toNanos();
        // New rows: what was written around the outage may rightly be old for a while.
        final Map<String, UUID> ids = this.seed.store();
        this.read(ids);
        while(this.statementsToRead(ids) > 0) {
            assertThat(System.nanoTime()).as("the cache is in use again").isLessThan(end);
            Thread.sleep(500);
        }
    }

    private Duration timeToRead(final Map<String, UUID> ids) {
        final long start = System.nanoTime();
        this.read(ids);
        return Duration.ofNanos(System.nanoTime() - start);
    }

    private long statementsToRead(final Map<String, UUID> ids) {
        final var statistics = this.factory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        this.read(ids);
        return statistics.getPrepareStatementCount();
    }

    private void read(final Map<String, UUID> ids) {
        try {
            this.mvc.perform(ApiRequests.of(this.apiBasePath.contextPath(), "admin", "GET", "/schools/{school}", null,
                                            ids))
                    .andExpect(status().isOk());
        } catch(final Exception failed) {
            throw new AssertionError("The request fails without Valkey", failed);
        }
    }

}
