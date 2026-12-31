package edu.lyra.members.api.config.cache;

import java.time.Duration;
import java.util.Map;

import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.cache.spi.support.SimpleTimestamper;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.codec.SerializationCodec;
import org.redisson.config.Config;
import org.redisson.config.SingleServerConfig;
import org.redisson.hibernate.RedissonRegionFactory;

/**
 * Redisson's cache of Hibernate, with its client made here instead of from a file of its settings. The rest about the
 * cache, this class among it, is in application.properties.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class ValkeyRegionFactory
        extends RedissonRegionFactory {

    /** The setting, among those of Hibernate, that names the Valkey. */
    static final String ADDRESS = "members.cache.address";

    // An instance of the function answers one request at a time: a few threads and connections are enough.
    private static final int           THREADS     = 2;
    private static final Duration      CONNECT     = Duration.ofSeconds(1);
    // A healthy Valkey answers in a millisecond; waiting longer only delays what the database can answer.
    private static final Duration      ANSWER      = Duration.ofMillis(250);

    @Override
    protected RedissonClient createRedissonClient(final StandardServiceRegistry registry, final Map properties) {
        final Config config = configuration(String.valueOf(properties.get(ADDRESS)));
        CacheAccess.grant(config, properties);
        return Redisson.create(config);
    }

    /**
     * Hibernate stamps what it caches, and each write, to tell which came first. Redisson keeps that time in Valkey,
     * which costs a call for every session and makes each one wait while Valkey hangs. The clock of this instance
     * answers instead: while the clocks of two instances differ by some time, an entry can stay, until it expires, if
     * one read it less than that before the other wrote it.
     */
    @Override
    public long nextTimestamp() {
        return SimpleTimestamper.next();
    }

    /**
     * @param address the Valkey to use: {@code redis://host:port}, or {@code rediss://} with TLS
     *
     * @return the client's settings
     */
    public static Config configuration(final String address) {
        final Config config = new Config();
        // Nothing but the types of the cache is read back from it (CacheRuntimeHints).
        config.setCodec(new SerializationCodec(ValkeyRegionFactory.class.getClassLoader(),
                                               CacheRuntimeHints.CACHED_TYPES));
        // Connects at the first use, so that the application starts while Valkey cannot be reached.
        config.setLazyInitialization(true);
        config.setThreads(THREADS);
        config.setNettyThreads(THREADS);
        final SingleServerConfig server = config.useSingleServer();
        server.setAddress(address);
        server.setConnectionMinimumIdleSize(1);
        server.setSubscriptionConnectionMinimumIdleSize(1);
        server.setConnectTimeout((int) CONNECT.toMillis());
        server.setTimeout((int) ANSWER.toMillis());
        // No retry: with one, Redisson waits only for the pause before it to get a connection, too little to open one
        // with TLS and a login, and fails a burst of requests. Without, it waits as long as for an answer.
        server.setRetryAttempts(0);
        return config;
    }

}
