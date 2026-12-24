package edu.lyra.members.api.config.jpa;

import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class IamDatabaseLoginPostProcessorTest {

    private final MockEnvironment  environment = new MockEnvironment();
    private final HikariDataSource database    = new HikariDataSource();

    IamDatabaseLoginPostProcessorTest() {
        this.database.setJdbcUrl("jdbc:postgresql://localhost:5432/members");
        this.database.setUsername("members_api");
    }

    @Test
    void logsInWithIamOnAwsWithoutAPassword() {
        this.environment.setProperty("AWS_REGION", "eu-west-1");

        assertThat(this.process(this.database)).isSameAs(this.database);
        assertThat(this.database.getCredentialsProvider()).isInstanceOf(IamDatabaseLogin.class);
    }

    @Test
    void usesThePasswordItIsGiven() {
        this.environment.setProperty("AWS_REGION", "eu-west-1");
        this.database.setPassword("secret");

        this.process(this.database);

        assertThat(this.database.getCredentialsProvider()).isNull();
    }

    @Test
    void doesNotUseIamOutsideAws() {
        this.process(this.database);

        assertThat(this.database.getCredentialsProvider()).isNull();
    }

    @Test
    void leavesEveryOtherBeanAlone() {
        this.environment.setProperty("AWS_REGION", "eu-west-1");

        assertThat(this.process("a bean")).isEqualTo("a bean");
    }

    private Object process(final Object bean) {
        final IamDatabaseLoginPostProcessor processor = new IamDatabaseLoginPostProcessor();
        processor.setEnvironment(this.environment);
        return processor.postProcessBeforeInitialization(bean, "bean");
    }

}
