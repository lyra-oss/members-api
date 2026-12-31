package edu.lyra.members.api.config.security;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.assertj.core.api.Assertions.assertThat;

class JwtMdcFilterClientTest
        extends JwtMdcFilterFixture {

    @Test
    void theLogsNameTheApplicationForAsLongAsItsRequestLasts()
            throws ServletException, IOException {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "RS256").claim(TokenClaims.CLIENT_ID, "reports")
                           .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        final AtomicReference<String> during = new AtomicReference<>();
        final FilterChain             chain  = (_, _) -> during.set(MDC.get("client.id"));

        this.filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);

        assertThat(during.get()).isEqualTo("reports");
        assertThat(MDC.get("client.id")).isNull();
    }

}
