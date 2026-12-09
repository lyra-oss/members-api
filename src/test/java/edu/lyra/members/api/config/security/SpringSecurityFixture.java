package edu.lyra.members.api.config.security;

import edu.lyra.members.api.config.web.ApiBasePath;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@Import(TestJwtDecoderConfiguration.class)
@Tag("spring")
abstract class SpringSecurityFixture {

    @Autowired
    MockMvc mvc;

    @Autowired
    ApiBasePath apiBasePath;

    ResultActions perform(final MockHttpServletRequestBuilder request)
            throws Exception {
        return mvc.perform(request.contextPath(this.base()));
    }

    String base() {
        return apiBasePath.contextPath();
    }

}
