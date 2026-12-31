package edu.lyra.members.api.config.security;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static java.util.UUID.randomUUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@Import(TestJwtDecoderConfiguration.class)
@Tag("spring")
class SpringSecurityConfigurationTest
        extends SpringSecurityFixture {

    @Test
    void testActuatorHealthPermitsAllWithoutAuthentication()
            throws Exception {
        this.perform(get(this.base() + "/actuator/health")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = { "liveness", "readiness" })
    void theProbesOfAPlatformAnswerWithoutAuthentication(final String probe)
            throws Exception {
        this.perform(get(this.base() + "/actuator/health/" + probe)).andExpect(status().isOk());
    }

    @Test
    void testActuatorInfoPermitsAllWithoutAuthentication()
            throws Exception {
        this.perform(get(this.base() + "/actuator/info")).andExpect(status().isNotFound());
    }

    @Test
    void testActuatorOtherEndpointsRequireAuthentication()
            throws Exception {
        this.perform(get(this.base() + "/actuator/beans")).andExpect(status().isUnauthorized());
    }

    @Test
    void testTheModulithEndpointDescribesTheModulesToAuthenticatedCallersOnly()
            throws Exception {
        this.perform(get(this.base() + "/actuator/modulith")).andExpect(status().isUnauthorized());
        //@formatter:off
        this.perform(get(this.base() + "/actuator/modulith").with(jwt()))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.kid.dependencies").isArray());
        //@formatter:on
    }

    @Test
    void testUnmappedRouteRequiresAuthentication()
            throws Exception {
        this.perform(get(this.base() + "/does-not-exist")).andExpect(status().isUnauthorized());
    }

    @Test
    void testUnmappedRouteReturnsNotFoundOnceAuthenticated()
            throws Exception {
        //@formatter:off
        this.perform(get(this.base() + "/does-not-exist").with(jwt()))
           .andExpect(status().isNotFound());
        //@formatter:on
    }

    @ParameterizedTest
    @ValueSource(strings = { "kids", "schools", "teachers", "classrooms" })
    void testListingIsAllowedWithReadScope(final String resource)
            throws Exception {
        //@formatter:off
        this.perform(get(this.base() + "/" + resource)
                .with(jwt().jwt(token -> token.claim(TokenClaims.ID, randomUUID().toString()))
                           .authorities(new SimpleGrantedAuthority("SCOPE_" + resource + ".read"))))
           .andExpect(status().isOk());
        //@formatter:on
    }

}
