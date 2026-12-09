package edu.lyra.members.api.config.security;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static java.util.UUID.randomUUID;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@Import(TestJwtDecoderConfiguration.class)
@Tag("spring")
class SpringSecurityWriteScopesTest
        extends SpringSecurityFixture {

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
