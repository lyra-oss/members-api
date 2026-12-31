package edu.lyra.members.api;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import edu.lyra.members.api.environment.Auth0Tenant;
import edu.lyra.members.api.environment.DeployedApplication;
import edu.lyra.members.api.environment.IntegrationTestEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * On AWS the function caches in ElastiCache, over TLS and with a login that IAM signs (IamCacheLogin). Without a cache
 * it answers all the same, from the database, so only its log shows that it got in.
 */
@EnabledIfSystemProperty(named = "it.platform", matches = "lambda")
class DeployedCacheIT {

    private static final String   CONNECTED = "connections initialized for floci";
    // The function's log reaches the test a moment after its answer does.
    private static final Duration LOG_DELAY = Duration.ofSeconds(10);

    @Test
    void theFunctionLogsInToItsCacheAndUsesIt() {
        final DeployedApplication application = IntegrationTestEnvironment.APPLICATION;
        final ApiSession          admin       =
                new ApiSession(application.baseUrl(), Auth0Tenant.tokenOf("school.admin@example.com"));

        assertThat(admin.read("/schools")).isEqualTo(admin.read("/schools"));

        await().pollInSameThread().atMost(LOG_DELAY)
               .untilAsserted(() -> assertThat(application.logs()).contains(CONNECTED));
        assertThat(application.logs()).doesNotContain("org.redisson.client.Redis");
    }

}
