package edu.lyra.members.api.config.cache;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import org.redisson.config.Credentials;
import org.redisson.config.CredentialsResolver;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.http.SdkHttpMethod;
import software.amazon.awssdk.http.SdkHttpRequest;
import software.amazon.awssdk.http.auth.aws.signer.AwsV4FamilyHttpSigner;
import software.amazon.awssdk.http.auth.aws.signer.AwsV4HttpSigner;

/**
 * The login to a Valkey that only lets in whom AWS IAM vouches for: the application signs a token with the
 * credentials of the role it runs as, and ElastiCache takes it as the password for 15 minutes. Signing it calls nobody.
 * The client asks for a login for every connection it opens, so none is ever made with an old token.
 */
class IamCacheLogin
        implements CredentialsResolver {

    private static final Duration VALID    = Duration.ofMinutes(15);
    private static final String   PROTOCOL = "http";

    private final String                 username;
    private final String                 region;
    private final AwsCredentialsProvider credentials;
    private final SdkHttpRequest         connect;

    /**
     * @param cache       the name of the replication group, which the token is for
     * @param username    the ElastiCache user, whose id is the same
     * @param region      the AWS Region of the cache
     * @param credentials the credentials of a role that may {@code elasticache:Connect} to it as that user
     */
    IamCacheLogin(
            final String cache,
            final String username,
            final String region,
            final AwsCredentialsProvider credentials
    ) {
        this.username    = username;
        this.region      = region;
        this.credentials = credentials;
        this.connect     = SdkHttpRequest.builder().method(SdkHttpMethod.GET).protocol(PROTOCOL).host(cache)
                                         .encodedPath("/").putRawQueryParameter("Action", "connect")
                                         .putRawQueryParameter("User", username).build();
    }

    @Override
    public CompletionStage<Credentials> resolve(final InetSocketAddress address) {
        return CompletableFuture.supplyAsync(() -> new Credentials(this.username, this.token()), Runnable::run);
    }

    /** The signed request without its protocol, as ElastiCache wants it. */
    private String token() {
        final SdkHttpRequest signed = AwsV4HttpSigner.create().sign(signing -> signing
                .identity(this.credentials.resolveCredentials())
                .request(this.connect)
                .putProperty(AwsV4FamilyHttpSigner.SERVICE_SIGNING_NAME, "elasticache")
                .putProperty(AwsV4HttpSigner.REGION_NAME, this.region)
                .putProperty(AwsV4FamilyHttpSigner.AUTH_LOCATION, AwsV4FamilyHttpSigner.AuthLocation.QUERY_STRING)
                .putProperty(AwsV4FamilyHttpSigner.EXPIRATION_DURATION, VALID)).request();
        return signed.getUri().toString().substring((PROTOCOL + "://").length());
    }

}
