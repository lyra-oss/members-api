package edu.lyra.members.api.performance;

import java.util.Map;

import edu.lyra.members.api.config.cache.ValkeyRegionFactory;
import org.redisson.Redisson;
import org.redisson.api.RMapCache;
import org.redisson.api.RType;
import org.redisson.api.RedissonClient;

import static org.assertj.core.api.Assertions.assertThat;

/** What Valkey holds, read as the application reads it: only the types it allows come back. */
final class CacheContents {

    private CacheContents() {
    }

    /** Reads every entry back, and checks that all but the times of the writes expire. */
    static void assertReadableAndExpiring(final String address) {
        final RedissonClient client = Redisson.create(ValkeyRegionFactory.configuration(address));
        try {
            int regions = 0;
            for(final String name : client.getKeys().getKeys()) {
                // The shared time is a plain value; the regions are maps.
                if(name.startsWith("members-") && client.getKeys().getType(name) == RType.MAP) {
                    regions++;
                    assertEntries(client.getMapCache(name), name.endsWith("timestamps-region"));
                }
            }
            assertThat(regions).isPositive();
        } finally {
            client.shutdown();
        }
    }

    private static void assertEntries(final RMapCache<Object, Object> region, final boolean timestamps) {
        for(final Map.Entry<Object, Object> entry : region.readAllEntrySet()) {
            final long left = region.remainTimeToLive(entry.getKey());
            if(timestamps) {
                assertThat(left).isEqualTo(-1);
            } else {
                assertThat(left).isBetween(1L, 300_000L);
            }
        }
    }

}
