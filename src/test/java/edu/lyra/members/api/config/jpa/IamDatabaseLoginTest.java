package edu.lyra.members.api.config.jpa;

import com.zaxxer.hikari.util.Credentials;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;

import static org.assertj.core.api.Assertions.assertThat;

class IamDatabaseLoginTest {

    private static final String HOST = "members-api.abcdefghijkl.eu-west-1.rds.amazonaws.com";

    @Test
    void signsATokenForTheUserAndTheDatabaseInsteadOfAPassword() {
        final Credentials login = login("jdbc:postgresql://" + HOST + ":5433/members?sslmode=verify-full");

        assertThat(login.getUsername()).isEqualTo("members_api");
        assertThat(login.getPassword()).startsWith(HOST + ":5433/?")
                                       .contains("Action=connect", "DBUser=members_api", "X-Amz-Expires=900",
                                                 "X-Amz-Credential=key%2F", "%2Feu-west-1%2Frds-db%2Faws4_request",
                                                 "X-Amz-Security-Token=session", "X-Amz-Signature=");
    }

    @Test
    void theTokenIsForThePortOfPostgresqlWhenTheUrlNamesNone() {
        assertThat(login("jdbc:postgresql://" + HOST + "/members").getPassword()).startsWith(HOST + ":5432/?");
    }

    private static Credentials login(final String url) {
        return new IamDatabaseLogin(url, "members_api", "eu-west-1", StaticCredentialsProvider.create(
                AwsSessionCredentials.create("key", "secret", "session"))).getCredentials();
    }

}
