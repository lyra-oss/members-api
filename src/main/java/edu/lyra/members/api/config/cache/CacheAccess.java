package edu.lyra.members.api.config.cache;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.util.Map;
import java.util.Objects;

import javax.net.ssl.TrustManagerFactory;
import org.redisson.config.Config;
import software.amazon.awssdk.auth.credentials.EnvironmentVariableCredentialsProvider;

/**
 * What a Valkey that is not open to anybody asks of its client: who it is (IamCacheLogin), and whose certificate it
 * believes. Both come from the settings that Terraform gives on AWS; without them, as on a developer's machine, the
 * client logs in as nobody.
 */
final class CacheAccess {

    /** The ElastiCache user to log in as; blank where the Valkey asks nobody who they are. */
    static final String USER   = "members.cache.user";
    /** The name of the replication group, which the login token is for. */
    static final String NAME   = "members.cache.name";
    /** The AWS Region of the cache. */
    static final String REGION = "members.cache.region";
    /** The certificate of a CA that Java does not trust, as PEM. */
    static final String CA     = "members.cache.ca";

    private CacheAccess() {
    }

    static void grant(final Config config, final Map<?, ?> settings) {
        final String user = setting(settings, USER);
        if(! user.isEmpty()) {
            // Lambda gives the credentials of the function's role as environment variables.
            config.setCredentialsResolver(new IamCacheLogin(setting(settings, NAME), user, setting(settings, REGION),
                                                            EnvironmentVariableCredentialsProvider.create()));
        }
        final String ca = setting(settings, CA);
        if(! ca.isEmpty()) {
            config.setSslTrustManagerFactory(trusting(ca));
        }
    }

    /** Trusts that CA alone, in place of those that Java ships. */
    private static TrustManagerFactory trusting(final String pem) {
        try {
            final KeyStore store = KeyStore.getInstance(KeyStore.getDefaultType());
            store.load(null, null);
            store.setCertificateEntry("cache", CertificateFactory.getInstance("X.509").generateCertificate(
                    new ByteArrayInputStream(pem.getBytes(StandardCharsets.US_ASCII))));
            final TrustManagerFactory trust =
                    TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            trust.init(store);
            return trust;
        } catch(final GeneralSecurityException | IOException e) {
            throw new IllegalArgumentException(CA + " is not a certificate in PEM", e);
        }
    }

    private static String setting(final Map<?, ?> settings, final String name) {
        return Objects.toString(settings.get(name), "");
    }

}
