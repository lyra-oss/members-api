package edu.lyra.members.api.cucumber;

import java.util.UUID;

import edu.lyra.members.api.config.security.TestClaims;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public abstract class AbstractResourceFeatures {

    protected static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ScenarioContext scenarioContext;

    @Value("${server.servlet.context-path}")
    protected String contextPath;

    protected void performWithBody(final MockHttpServletRequestBuilder request, final Object body)
            throws Exception {
        this.perform(request.contentType(APPLICATION_JSON).content(OBJECT_MAPPER.writeValueAsString(body)));
    }

    protected void perform(final MockHttpServletRequestBuilder request)
            throws Exception {
        this.scenarioContext.setResultActions(this.mvc.perform(
                request.with(this.scenarioContext.getJwtProcessor()).contextPath(this.contextPath)));
    }

    protected UUID idOf(final String key) {
        final String location = this.scenarioContext.getLocation(key);
        return UUID.fromString(location.substring(location.lastIndexOf('/') + 1));
    }

    protected static RequestPostProcessor adminJwt(final String scope) {
        return jwt().jwt(builder -> builder.claim(TestClaims.ID, UUID.randomUUID().toString()))
                    .authorities(new SimpleGrantedAuthority("SCOPE_" + scope),
                                 new SimpleGrantedAuthority("ROLE_admin"));
    }

    /**
     * Performs a setup step as an admin, which must succeed with no content.
     */
    protected void performAsAdmin(final MockHttpServletRequestBuilder request, final String scope)
            throws Exception {
        this.mvc.perform(request.with(adminJwt(scope)).contextPath(this.contextPath))
                .andExpect(status().isNoContent());
    }

    protected void updateSurname(final String location, final String surname)
            throws Exception {
        this.performWithBody(patch(location), OBJECT_MAPPER.createObjectNode().put("surname", surname));
    }

}
