package edu.lyra.members.api.environment;

import edu.lyra.members.api.TestMembersApiApplication;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Starts the PostgreSQL container the application needs at development time, replacing the {@code compose.yml}-based
 * {@code spring-boot-docker-compose} setup. Imported by {@link TestMembersApiApplication} for
 * {@code mvn spring-boot:test-run}.
 *
 * <p>The JWT issuer URI is not set here: unlike PostgreSQL's connection details, which are wired through a bean
 * ({@link ServiceConnection}, resolved by ordinary dependency injection), it is an environment property that
 * {@code OAuth2ResourceServerAutoConfiguration} needs already present when its {@code @ConditionalOnProperty}-gated
 * {@code JwtDecoder} bean is evaluated, so {@link TestMembersApiApplication} passes it on the command line.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestEnvironmentConfiguration {

    /** Aurora DSQL compares text byte by byte, so the PostgreSQL that stands for it does too. */
    public static final String LIKE_DSQL = "--locale=C --encoding=UTF8";

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        //@formatter:off
        return new PostgreSQLContainer(DockerImageName.parse("postgres:18.1"))
                .withDatabaseName("members")
                .withUsername("members")
                .withPassword("members")
                .withEnv("POSTGRES_INITDB_ARGS", LIKE_DSQL);
        //@formatter:on
    }

}
