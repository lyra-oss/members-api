package edu.lyra.members.api.config.jpa;

import java.net.URI;

import com.zaxxer.hikari.HikariCredentialsProvider;
import com.zaxxer.hikari.util.Credentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.rds.RdsUtilities;

/**
 * The login of a database user that has no password. AWS IAM vouches for the application instead: it signs a token
 * with the credentials of the role it runs as, and RDS takes that token as the password for 15 minutes. Signing it
 * calls nobody. Hikari asks for a login for every connection it opens, so none is ever made with an old token.
 */
class IamDatabaseLogin
        implements HikariCredentialsProvider {

    private static final int POSTGRES_PORT = 5432;

    private final String       username;
    private final String       host;
    private final int          port;
    private final RdsUtilities rds;

    /**
     * @param url         the JDBC URL of the database, whose host has to be the name RDS gave it
     * @param username    the database user, a member of {@code rds_iam}
     * @param region      the AWS Region of the database
     * @param credentials the credentials of a role that may {@code rds-db:connect} as that user
     */
    IamDatabaseLogin(
            final String url,
            final String username,
            final String region,
            final AwsCredentialsProvider credentials
    ) {
        final URI database = URI.create(url.substring("jdbc:".length()));
        this.username = username;
        this.host     = database.getHost();
        this.port     = database.getPort() == -1 ? POSTGRES_PORT : database.getPort();
        this.rds      = RdsUtilities.builder().region(Region.of(region)).credentialsProvider(credentials).build();
    }

    @Override
    public Credentials getCredentials() {
        final String token = this.rds.generateAuthenticationToken(
                request -> request.hostname(this.host).port(this.port).username(this.username));
        return Credentials.of(this.username, token);
    }

}
