package edu.lyra.members.api.config.cache;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;

import static org.assertj.core.api.Assertions.assertThat;

/** What application.properties says about the cache: a slip there fails quietly, by caching wrongly or not at all. */
class CacheSettingsTest {

    private static final String HIBERNATE = "spring.jpa.properties.hibernate.cache.";

    private final Properties settings;

    CacheSettingsTest()
            throws IOException {
        this.settings = PropertiesLoaderUtils.loadProperties(new ClassPathResource("application.properties"));
    }

    @Test
    void leavesTheCacheOffUnlessItIsTurnedOn() {
        assertThat(this.settings).containsEntry("members.cache.enabled", "false")
                                 .containsEntry(HIBERNATE + "use_second_level_cache", "${members.cache.enabled}")
                                 .containsEntry(HIBERNATE + "use_query_cache", "${members.cache.enabled}");
    }

    @Test
    void cachesEveryEntityInValkeyAndLooksForTheDatabaseWithoutIt() {
        assertThat(this.settings)
                .containsEntry(HIBERNATE + "region.factory_class", ValkeyRegionFactory.class.getName())
                .containsEntry("spring.jpa.properties." + ValkeyRegionFactory.ADDRESS, "${members.cache.address}")
                .containsEntry("spring.jpa.properties.jakarta.persistence.sharedCache.mode", "ALL")
                .containsEntry(HIBERNATE + "default_cache_concurrency_strategy", "read-write")
                .containsEntry(HIBERNATE + "redisson.fallback", "true");
    }

    @Test
    void expiresEverythingButTheTimesOfTheWrites() {
        assertThat(this.settings)
                .containsEntry(HIBERNATE + "redisson.entity.expiration.time_to_live", "300000")
                .containsEntry(HIBERNATE + "redisson.collection.expiration.time_to_live", "300000")
                .containsEntry(HIBERNATE + "redisson.query.expiration.time_to_live", "300000")
                .doesNotContainKey(HIBERNATE + "redisson.timestamps.expiration.time_to_live");
    }

    // Terraform sets members.cache.*, and Lambda AWS_REGION: a line lost here would leave the client without a login.
    @Test
    void handsTheClientItsLogin() {
        assertThat(this.settings)
                .containsEntry("spring.jpa.properties." + CacheAccess.USER, "${members.cache.user}")
                .containsEntry("spring.jpa.properties." + CacheAccess.NAME, "${members.cache.name}")
                .containsEntry("spring.jpa.properties." + CacheAccess.CA, "${members.cache.ca}")
                .containsEntry("spring.jpa.properties." + CacheAccess.REGION, "${AWS_REGION:}");
    }

    // In a directory of its own: Spring's AOT step writes a file of the same name in that of the application.
    @Test
    void buildsTheNativeImageWithTheArenasThatTheValkeyClientCloses()
            throws IOException {
        assertThat(new ClassPathResource("META-INF/native-image/edu.lyra/valkey-client/native-image.properties")
                           .getContentAsString(StandardCharsets.UTF_8))
                .contains("Args = -H:+UnlockExperimentalVMOptions -H:+SharedArenaSupport");
    }

}
