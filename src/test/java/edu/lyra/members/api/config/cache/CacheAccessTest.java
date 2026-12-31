package edu.lyra.members.api.config.cache;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import javax.net.ssl.X509TrustManager;
import org.junit.jupiter.api.Test;
import org.redisson.config.Config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class CacheAccessTest {

    // Any CA that Java does not ship: that of the database is in the repository.
    private static final Path CA = Path.of("infra", "aws", "modules", "platform", "rds-ca-rsa2048-g1-eu-west-1.pem");

    private static Config configWith(final Map<String, String> settings) {
        final Config config = new Config();
        CacheAccess.grant(config, settings);
        return config;
    }

    @Test
    void logsInAsNobodyAndTrustsWhatJavaTrustsUnlessTheSettingsSayOtherwise() {
        for(final Map<String, String> settings : List.of(
                Map.<String, String>of(), Map.of(CacheAccess.USER, "", CacheAccess.CA, ""))) {
            final Config config = configWith(settings);

            assertThat(config.getCredentialsResolver()).isNotInstanceOf(IamCacheLogin.class);
            assertThat(config.getSslTrustManagerFactory()).isNull();
        }
    }

    @Test
    void logsInWithIamAsTheUserThatTheSettingsName() {
        final Config config = configWith(Map.of(CacheAccess.USER, "members-api", CacheAccess.NAME, "members-api",
                                                CacheAccess.REGION, "eu-west-1"));

        assertThat(config.getCredentialsResolver()).isInstanceOf(IamCacheLogin.class);
    }

    @Test
    void trustsOnlyTheCaThatTheSettingsName() throws IOException {
        final Config config = configWith(Map.of(CacheAccess.CA, Files.readString(CA)));

        final var trusted =
                ((X509TrustManager) config.getSslTrustManagerFactory().getTrustManagers()[0]).getAcceptedIssuers();
        assertThat(trusted).singleElement()
                           .satisfies(ca -> assertThat(ca.getSubjectX500Principal().getName()).contains("RDS"));
    }

    @Test
    void refusesACaThatIsNoCertificate() {
        assertThatIllegalArgumentException().isThrownBy(() -> configWith(Map.of(CacheAccess.CA, "not a certificate")))
                                            .withMessage("members.cache.ca is not a certificate in PEM");
    }

}
