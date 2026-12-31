package edu.lyra.members.api.performance;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import edu.lyra.members.api.config.cache.ValkeyRegionFactory;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.redisson.config.Credentials;

import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Opening a connection with TLS and a login takes many times longer than a command does. Commands that need a new one
 * must wait for it, not fail and leave the database to answer.
 */
@Tag("spring") // Needs a container, so it is no judge of mutants.
class CacheSlowConnectionTest {

    // What the login holds back every new connection by: more than a pause between retries, less than an answer's wait.
    private static final Duration LOGIN = Duration.ofMillis(100);

    @Test
    void servesABurstWhileItsConnectionsAreStillOpening() {
        final Config config = ValkeyRegionFactory.configuration(ValkeyFixture.address());
        config.setCredentialsResolver(address -> CompletableFuture.supplyAsync(
                () -> new Credentials(null, null),
                CompletableFuture.delayedExecutor(LOGIN.toMillis(), TimeUnit.MILLISECONDS)));
        final RedissonClient client = Redisson.create(config);
        try {
            final var burst = IntStream.range(0, 8)
                    .mapToObj(number -> client.getBucket("burst" + number).setAsync("x").toCompletableFuture())
                    .toArray(CompletableFuture[]::new);

            assertThatCode(() -> CompletableFuture.allOf(burst).join()).doesNotThrowAnyException();
        } finally {
            client.shutdown();
        }
    }

}
