package edu.lyra.members.api.config.security;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static java.util.UUID.randomUUID;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@Import(TestJwtDecoderConfiguration.class)
@Tag("spring")
class SpringSecurityReadScopesTest
        extends SpringSecurityFixture {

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

    @Test
    void testListingParentsAlsoRequiresTheAdultsPermission()
            throws Exception {
        //@formatter:off
        this.perform(get(this.base() + "/parents")
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_parents.read"))))
           .andExpect(status().isForbidden());
        this.perform(get(this.base() + "/parents")
                .with(jwt().jwt(token -> token.claim(TokenClaims.ID, randomUUID().toString()))
                           .authorities(new SimpleGrantedAuthority("SCOPE_parents.read"),
                                        new SimpleGrantedAuthority("SCOPE_adults.read"),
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

}
