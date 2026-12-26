package edu.lyra.members.api.config.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.web.firewall.HttpFirewall;
import org.springframework.security.web.firewall.RequestRejectedException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpFirewallTest {

    private final HttpFirewall firewall = new SpringSecurityConfiguration().httpFirewall();

    @ParameterizedTest
    @ValueSource(strings = { "DELETE", "GET", "HEAD", "OPTIONS", "PATCH", "POST", "PUT", "QUERY" })
    void theMethodsOfHttpReachTheEndpoints(final String method) {
        final MockHttpServletRequest request = new MockHttpServletRequest(method, "/v0/kids");
        assertThat(this.firewall.getFirewalledRequest(request).getMethod()).isEqualTo(method);
    }

    @Test
    void anyOtherMethodAndAMisleadingPathDoNot() {
        final MockHttpServletRequest trace = new MockHttpServletRequest("TRACE", "/v0/kids");
        assertThatThrownBy(() -> this.firewall.getFirewalledRequest(trace))
                .isInstanceOf(RequestRejectedException.class);
        final MockHttpServletRequest path = new MockHttpServletRequest("GET", "/v0/kids/%2e%2e/adults");
        assertThatThrownBy(() -> this.firewall.getFirewalledRequest(path))
                .isInstanceOf(RequestRejectedException.class);
    }

}
