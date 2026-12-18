package edu.lyra.members.api.config.security;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtTypeValidator;

/**
 * Accepts access tokens whose {@code typ} header is {@code at+jwt}, as RFC 9068 requires and Auth0 sends. Spring
 * Security only accepts {@code JWT} by default, and turns every such token away.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Configuration(proxyBeanMethods = false)
class AccessTokenTypeConfiguration {

    @Bean
    JwtTypeValidator accessTokenTypeValidator() {
        return new JwtTypeValidator(List.of("JWT", "at+jwt"));
    }

}
