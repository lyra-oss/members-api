package edu.lyra.members.api.config.jpa;

import com.zaxxer.hikari.HikariDataSource;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.EnvironmentVariableCredentialsProvider;

/**
 * Has the application log in to its database with IAM when it runs on AWS (Lambda sets {@code AWS_REGION} and the
 * credentials of the function's role) and was given no password. It decides as it starts, and not with a bean
 * condition: the native image fixes those when it is built.
 */
@Component
@RequiredArgsConstructor
class IamDatabaseLoginPostProcessor
        implements BeanPostProcessor {

    private final Environment environment;

    @Override
    public Object postProcessBeforeInitialization(final Object bean, final String beanName) {
        if(bean instanceof final HikariDataSource database) {
            logInWithIam(database, this.environment);
        }
        return bean;
    }

    static void logInWithIam(final HikariDataSource database, final Environment environment) {
        final String region = environment.getProperty("AWS_REGION");
        if(region != null && database.getPassword() == null) {
            database.setCredentialsProvider(new IamDatabaseLogin(database.getJdbcUrl(), database.getUsername(), region,
                                                                 EnvironmentVariableCredentialsProvider.create()));
        }
    }

}
