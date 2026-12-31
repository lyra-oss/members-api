package edu.lyra.members.api.config.cache;

import java.util.Map;

import org.hibernate.cache.spi.support.SimpleTimestamper;
import org.junit.jupiter.api.Test;
import org.redisson.api.RedissonClient;
import org.redisson.codec.SerializationCodec;
import org.redisson.config.Config;
import org.redisson.config.SingleServerConfig;

import static org.assertj.core.api.Assertions.assertThat;

class ValkeyRegionFactoryTest {

    private static final String ADDRESS = "rediss://valkey.example:6379";

    @Test
    void connectsAtTheFirstUseWithFewThreadsAndShortWaits() {
        final Config             config = ValkeyRegionFactory.configuration(ADDRESS);
        final SingleServerConfig server = config.useSingleServer();

        assertThat(config.isLazyInitialization()).isTrue();
        assertThat(config.getThreads()).isEqualTo(2);
        assertThat(config.getNettyThreads()).isEqualTo(2);
        assertThat(config.getCodec()).isInstanceOf(SerializationCodec.class);
        assertThat(server.getAddress()).isEqualTo(ADDRESS);
        assertThat(server.getConnectionMinimumIdleSize()).isEqualTo(1);
        assertThat(server.getSubscriptionConnectionMinimumIdleSize()).isEqualTo(1);
        assertThat(server.getConnectTimeout()).isEqualTo(1000);
        assertThat(server.getTimeout()).isEqualTo(250);
        assertThat(server.getRetryAttempts()).isZero();
    }

    @Test
    void makesAClientForTheAddressOfTheSettingsWhileValkeyCannotBeReached() {
        final RedissonClient client = new ValkeyRegionFactory()
                .createRedissonClient(null, Map.of(ValkeyRegionFactory.ADDRESS, ADDRESS));

        assertThat(client.getConfig().useSingleServer().getAddress()).isEqualTo(ADDRESS);
        client.shutdown();
    }

    @Test
    void givesTheClientTheLoginThatItsSettingsName() {
        final RedissonClient client = new ValkeyRegionFactory().createRedissonClient(null, Map.of(
                ValkeyRegionFactory.ADDRESS, ADDRESS, CacheAccess.USER, "members-api"));

        assertThat(client.getConfig().getCredentialsResolver()).isInstanceOf(IamCacheLogin.class);
        client.shutdown();
    }

    @Test
    void stampsWithTheClockOfThisInstanceWithoutAskingValkey() {
        // Not started, so it has no client: asking Valkey would fail.
        final ValkeyRegionFactory factory = new ValkeyRegionFactory();
        final long                before  = SimpleTimestamper.next();

        assertThat(factory.nextTimestamp()).isGreaterThan(before).isLessThan(SimpleTimestamper.next());
    }

}
