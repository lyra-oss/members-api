package edu.lyra.members.api.config.security;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.assertj.core.api.Assertions.assertThat;

/** A person calls with their id in the token; an application that calls on its own behalf has none. */
class CallerTest {

    private static final String PERSON = UUID.randomUUID().toString();

    @AfterEach
    void forgetTheCaller() {
        SecurityContextHolder.clearContext();
    }

    private static void authenticate(final String claim, final String value) {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim(claim, value).build();
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_admin"))));
    }

    @Test
    void anApplicationIsNeverAnAdministrator() {
        authenticate(TokenClaims.CLIENT_ID, "reports");
        assertThat(AuthenticatedPrincipal.isAdmin()).isFalse();
    }

    @Test
    void aPersonIsRecordedByTheirId() {
        authenticate(TokenClaims.ID, PERSON);
        assertThat(AuthenticatedPrincipal.currentCaller()).contains(PERSON);
    }

    @Test
    void anApplicationIsRecordedByItsClientIdAndMarkedAsOne() {
        authenticate(TokenClaims.CLIENT_ID, "reports");
        assertThat(AuthenticatedPrincipal.currentCaller()).contains("client:reports");
    }

    @Test
    void theAuthorizedPartyNamesTheApplicationWhenThereIsNoClientId() {
        authenticate(TokenClaims.AUTHORIZED_PARTY, "reports");
        assertThat(AuthenticatedPrincipal.currentCaller()).contains("client:reports");
    }

    @Test
    void aTokenThatNamesNeitherHasNoCaller() {
        authenticate("sub", "someone");
        assertThat(AuthenticatedPrincipal.currentCaller()).isEmpty();
    }

}
