package edu.lyra.members.api.config.security;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Every way the filters refuse a request ends in the log. */
class SpringSecurityRefusalsTest
        extends SpringSecurityFixture {

    @RegisterExtension
    final RecordedLog log = RecordedLog.of(LoggedRefusals.class);

    /** Refuses a token as the decoder of the application does: the shared one of the tests fails as a broken one. */
    @MockitoBean
    private JwtDecoder decoder;

    @Test
    void aRequestWithoutATokenIsWritten()
            throws Exception {
        this.perform(get(this.base() + "/kids")).andExpect(status().isUnauthorized());

        assertThat(this.log.messages()).singleElement().asString().contains("status=401");
    }

    @Test
    void aRequestWithAWrongTokenIsWritten()
            throws Exception {
        when(this.decoder.decode("wrong")).thenThrow(new BadJwtException("no"));

        this.perform(get(this.base() + "/kids").header("Authorization", "Bearer wrong"))
            .andExpect(status().isUnauthorized());

        assertThat(this.log.messages()).singleElement().asString().contains("status=401");
    }

    @Test
    void aRequestWithoutThePermissionIsWritten()
            throws Exception {
        final UUID kid = UUID.randomUUID();

        this.perform(delete(this.base() + "/kids/" + kid).with(jwt())).andExpect(status().isForbidden());

        assertThat(this.log.messages()).singleElement().asString()
                                       .contains("status=403", "route=/kids/{id}", "ids=[" + kid + "]");
    }

    /** Refused by a policy, once the filters let it through. */
    @Test
    void aRequestThatAPolicyRefusesIsWritten()
            throws Exception {
        final UUID adult = UUID.randomUUID();

        this.perform(put(this.base() + "/adults/" + adult + "/parent")
                             .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_adults.update"))))
            .andExpect(status().isForbidden());

        assertThat(this.log.messages()).singleElement().asString()
                                       .contains("status=403", "route=/adults/{id}/parent", "ids=[" + adult + "]");
    }

}
