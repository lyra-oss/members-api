package edu.lyra.members.api.config.security;

import java.util.List;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.firewall.HttpFirewall;
import org.springframework.security.web.firewall.StrictHttpFirewall;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Wires the OAuth2 resource server and delegates every access decision, endpoint by endpoint, to
 * {@link SecurityRequirementAuthorizationManager} reading each controller method's
 * {@link SecurityRequirement @SecurityRequirement}. This configuration itself only carries the handful of rules
 * that are not a single {@code ..rest} controller's business: the actuator's health/info probes (infrastructure,
 * permitted without authentication) and the JWT-to-authorities conversion feeding every access check.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Configuration
@ImportRuntimeHints(SecurityRequirementRuntimeHints.class)
class SpringSecurityConfiguration {

    private static final List<String> METHODS =
            List.of("DELETE", "GET", "HEAD", "OPTIONS", "PATCH", "POST", "PUT", "QUERY");

    private static final String ACTUATOR_HEALTH     = "/actuator/health";
    private static final String ACTUATOR_HEALTH_ANY = "/actuator/health/**";
    private static final String ACTUATOR_INFO       = "/actuator/info";

    /** A field, and no local of the chain's method: SonarCloud reads only a method without locals as stateless. */
    private final LoggedRefusals refusals = new LoggedRefusals();

    /**
     * Lets every method of HTTP through to Spring MVC, which refuses those that an endpoint does not have (405):
     * Spring Security does not know {@code QUERY} yet, and answered that the request was wrong (400).
     *
     * @return the firewall, as strict as Spring Security's default about the rest
     */
    @Bean
    HttpFirewall httpFirewall() {
        final StrictHttpFirewall firewall = new StrictHttpFirewall();
        firewall.setAllowedHttpMethods(METHODS);
        return firewall;
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            final HttpSecurity http,
            final JwtAuthenticationConverter jwtAuthenticationConverter,
            @Qualifier("requestMappingHandlerMapping") final RequestMappingHandlerMapping handlerMapping
    ) {
        //@formatter:off
        return http.authorizeHttpRequests(auth -> auth
                           .dispatcherTypeMatchers(DispatcherType.ERROR)
                                   .permitAll()
                           .requestMatchers(ACTUATOR_HEALTH, ACTUATOR_HEALTH_ANY, ACTUATOR_INFO)
                                   .permitAll()
                           .anyRequest()
                                   .access(new SecurityRequirementAuthorizationManager(handlerMapping)))
                   .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                   .csrf(AbstractHttpConfigurer::disable)
                   // Both, for a request with a token that is refused and for one with none.
                   .exceptionHandling(refused -> refused.authenticationEntryPoint(this.refusals)
                                                        .accessDeniedHandler(this.refusals))
                   .oauth2ResourceServer(oauth2 -> oauth2
                           .authenticationEntryPoint(this.refusals)
                           .accessDeniedHandler(this.refusals)
                           .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
                   .addFilterAfter(new JwtMdcFilter(), BearerTokenAuthenticationFilter.class)
                   .build();
        //@formatter:on
    }

}
