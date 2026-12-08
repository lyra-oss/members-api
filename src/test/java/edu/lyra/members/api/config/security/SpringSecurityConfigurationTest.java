package edu.lyra.members.api.config.security;

import edu.lyra.members.api.config.web.ApiBasePath;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static java.util.UUID.randomUUID;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@Import(TestJwtDecoderConfiguration.class)
@Tag("spring")
class SpringSecurityConfigurationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ApiBasePath apiBasePath;

    @ParameterizedTest
    @MethodSource("edu.lyra.members.api.config.CrudResourceNames#stream")
    void testCreatingRequiresTheCreateScope(final String resource)
            throws Exception {
        //@formatter:off
        this.perform(post(this.base() + "/" + resource)
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_other.scope")))
                .contentType(APPLICATION_JSON)
                .content("{}"))
           .andExpect(status().isForbidden());
        //@formatter:on
    }

    private ResultActions perform(final MockHttpServletRequestBuilder request)
            throws Exception {
        return mvc.perform(request.contextPath(this.base()));
    }

    private String base() {
        return apiBasePath.contextPath();
    }

    @Test
    void testActuatorHealthPermitsAllWithoutAuthentication()
            throws Exception {
        this.perform(get(this.base() + "/actuator/health")).andExpect(status().isOk());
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
    @MethodSource("edu.lyra.members.api.config.CrudResourceNames#stream")
    void testListingRequiresAuthentication(final String resource)
            throws Exception {
        this.perform(get(this.base() + "/" + resource)).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @MethodSource("edu.lyra.members.api.config.CrudResourceNames#stream")
    void testListingRequiresReadScope(final String resource)
            throws Exception {
        //@formatter:off
        this.perform(get(this.base() + "/" + resource)
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_other.scope"))))
           .andExpect(status().isForbidden());
        //@formatter:on
    }

    @ParameterizedTest
    @ValueSource(strings = { "kids", "schools", "teachers", "classrooms" })
    void testListingIsAllowedWithReadScope(final String resource)
            throws Exception {
        //@formatter:off
        this.perform(get(this.base() + "/" + resource)
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_" + resource + ".read"))))
           .andExpect(status().isOk());
        //@formatter:on
    }

    @Test
    void testListingParentsAlsoRequiresTheAdminRole()
            throws Exception {
        //@formatter:off
        this.perform(get(this.base() + "/parents")
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_parents.read"))))
           .andExpect(status().isForbidden());
        this.perform(get(this.base() + "/parents")
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_parents.read"),
                                        new SimpleGrantedAuthority("ROLE_admin"))))
           .andExpect(status().isOk());
        //@formatter:on
    }

    @ParameterizedTest
    @MethodSource("edu.lyra.members.api.config.CrudResourceNames#stream")
    void testGettingSingleItemRequiresAuthentication(final String resource)
            throws Exception {
        this.perform(get(this.base() + "/" + resource + "/" + randomUUID())).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @MethodSource("edu.lyra.members.api.config.CrudResourceNames#stream")
    void testGettingSingleItemRequiresReadScope(final String resource)
            throws Exception {
        //@formatter:off
        this.perform(get(this.base() + "/" + resource + "/" + randomUUID())
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_other.scope"))))
           .andExpect(status().isForbidden());
        //@formatter:on
    }

    @ParameterizedTest
    @MethodSource("edu.lyra.members.api.config.CrudResourceNames#stream")
    void testGettingSingleItemIsAllowedWithReadScope(final String resource)
            throws Exception {
        //@formatter:off
        this.perform(get(this.base() + "/" + resource + "/" + randomUUID())
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_" + resource + ".read"))))
           .andExpect(status().isNotFound());
        //@formatter:on
    }

    @ParameterizedTest
    @MethodSource("edu.lyra.members.api.config.CrudResourceNames#stream")
    void testItemPatchRequiresAuthentication(final String resource)
            throws Exception {
        //@formatter:off
        this.perform(patch(this.base() + "/" + resource + "/" + randomUUID())
                .with(csrf())
                .contentType(APPLICATION_JSON)
                .content("{}"))
           .andExpect(status().isUnauthorized());
        //@formatter:on
    }

    @ParameterizedTest
    @MethodSource("edu.lyra.members.api.config.CrudResourceNames#stream")
    void testItemPatchRequiresUpdateScope(final String resource)
            throws Exception {
        //@formatter:off
        this.perform(patch(this.base() + "/" + resource + "/" + randomUUID())
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_other.scope")))
                .contentType(APPLICATION_JSON)
                .content("{}"))
           .andExpect(status().isForbidden());
        //@formatter:on
    }

}
