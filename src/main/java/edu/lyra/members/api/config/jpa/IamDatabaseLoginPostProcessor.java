package edu.lyra.members.api.config.jpa;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.EnvironmentVariableCredentialsProvider;

/**
 * Has the application log in to its database with IAM when it runs on AWS (Lambda sets {@code AWS_REGION} and the
 * credentials of the function's role) and was given no password. It decides as it starts, and not with a bean
 * condition: the native image fixes those when it is built.
 */
@Component
class IamDatabaseLoginPostProcessor
        implements BeanPostProcessor, EnvironmentAware {

    private Environment environment;

    @Override
    public void setEnvironment(final Environment environment) {
        this.environment = environment;
    }

    @Override
    public Object postProcessBeforeInitialization(final Object bean, final String beanName) {
        final String region = this.environment.getProperty("AWS_REGION");
        if(region != null && bean instanceof final HikariDataSource database && database.getPassword() == null) {
            database.setCredentialsProvider(new IamDatabaseLogin(database.getJdbcUrl(), database.getUsername(), region,
                                                                 EnvironmentVariableCredentialsProvider.create()));
        }
        return bean;
    }

}
