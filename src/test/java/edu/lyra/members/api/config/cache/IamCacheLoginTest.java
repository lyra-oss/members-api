package edu.lyra.members.api.config.cache;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.redisson.config.Credentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.core.exception.SdkClientException;

import static org.assertj.core.api.Assertions.assertThat;

class IamCacheLoginTest {

    private static final InetSocketAddress ANYWHERE = InetSocketAddress.createUnresolved("cache", 6379);

    private static IamCacheLogin loginWith(final AwsCredentialsProvider credentials) {
        return new IamCacheLogin("the-cache", "the-user", "eu-west-1", credentials);
    }

    private static Credentials resolve(final IamCacheLogin login) {
        return login.resolve(ANYWHERE).toCompletableFuture().join();
    }

    @Test
    void logsInAsTheUserWithATokenThatIamSignedForTheCache() {
        final Credentials login = resolve(
                loginWith(() -> AwsSessionCredentials.create("AKIDEXAMPLE", "secret", "session")));

        assertThat(login.getUsername()).isEqualTo("the-user");
        // As ElastiCache wants it: a signed request for the replication group, without its protocol.
        assertThat(login.getPassword())
                .startsWith("the-cache/?")
                .contains("Action=connect", "User=the-user", "X-Amz-Algorithm=AWS4-HMAC-SHA256",
                          "%2Feu-west-1%2Felasticache%2Faws4_request", "X-Amz-Expires=900",
                          "X-Amz-Security-Token=session", "X-Amz-Signature=");
    }

    @Test
    void signsWithTheCredentialsOfTheMomentEveryTimeTheClientConnects() {
        final AtomicInteger key   = new AtomicInteger();
        final IamCacheLogin login =
                loginWith(() -> AwsSessionCredentials.create("KEY" + key.incrementAndGet(), "secret", "session"));

        assertThat(resolve(login).getPassword()).contains("X-Amz-Credential=KEY1%2F");
        assertThat(resolve(login).getPassword()).contains("X-Amz-Credential=KEY2%2F");
    }

    @Test
    void failsTheLoginInItsResultWithoutCredentials() {
        final IamCacheLogin login = loginWith(() -> {
            throw SdkClientException.create("No credentials");
        });

        assertThat(login.resolve(ANYWHERE).toCompletableFuture())
                .failsWithin(Duration.ZERO)
                .withThrowableThat()
                .havingRootCause()
                .withMessage("No credentials");
    }

}
