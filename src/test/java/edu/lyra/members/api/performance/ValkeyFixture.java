package edu.lyra.members.api.performance;

import edu.lyra.members.api.environment.IntegrationTestEnvironment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;

/** An application whose cache is on, with a Valkey of its own. */
abstract class ValkeyFixture {

    static final String IMAGE = IntegrationTestEnvironment.VALKEY_IMAGE;

    private static final GenericContainer<?> VALKEY = new GenericContainer<>(IMAGE).withExposedPorts(6379);

    static boolean dockerIsHereOrThisIsCi() {
        return System.getenv("CI") != null || DockerClientFactory.instance().isDockerAvailable();
    }

    static String address() {
        VALKEY.start();
        return "redis://" + VALKEY.getHost() + ':' + VALKEY.getMappedPort(6379);
    }

    @DynamicPropertySource
    static void valkey(final DynamicPropertyRegistry registry) {
        registry.add("members.cache.enabled", () -> true);
        registry.add("members.cache.address", ValkeyFixture::address);
    }

}
