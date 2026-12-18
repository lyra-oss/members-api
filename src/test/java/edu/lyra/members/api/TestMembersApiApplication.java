package edu.lyra.members.api;

import java.util.stream.Stream;

import edu.lyra.members.api.environment.Auth0Tenant;
import edu.lyra.members.api.environment.TestEnvironmentConfiguration;
import org.springframework.boot.SpringApplication;

/**
 * Entry point for {@code mvn spring-boot:test-run}: delegates to {@link MembersApiApplication#main} on the test
 * classpath, with {@link TestEnvironmentConfiguration} imported so PostgreSQL starts automatically as a
 * {@code @ServiceConnection} bean, accepting the tokens of the Auth0 development tenant.
 *
 * <p>The issuer is appended as a command-line argument rather than wired through a bean:
 * {@code OAuth2ResourceServerAutoConfiguration}'s {@code JwtDecoder} bean is {@code @ConditionalOnProperty}-gated, and
 * that condition is evaluated before any bean in {@link TestEnvironmentConfiguration} runs.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class TestMembersApiApplication {

    /**
     * Delegates to {@link MembersApiApplication#main} with the tenant's issuer appended to {@code args}.
     *
     * @param args the command-line arguments, forwarded on to {@link MembersApiApplication#main}
     */
    static void main(final String[] args) {
        //@formatter:off
        final String[] withEnvironment = Stream.concat(Stream.of(args), Stream.of(
                "--spring.security.oauth2.resourceserver.jwt.issuer-uri=" + Auth0Tenant.ISSUER,
                "--spring.jpa.properties.jakarta.persistence.schema-generation.database.action=create-drop"))
                .toArray(String[]::new);
        //@formatter:on
        SpringApplication.from(MembersApiApplication::main).with(TestEnvironmentConfiguration.class)
                         .run(withEnvironment);
    }

}
