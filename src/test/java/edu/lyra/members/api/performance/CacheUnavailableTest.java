package edu.lyra.members.api.performance;

import java.util.Map;
import java.util.UUID;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Nothing listens on port 1: the application starts, and the database answers in the cache's place. */
@AutoConfigureMockMvc
@SpringBootTest(properties = { "members.cache.enabled=true", "members.cache.address=redis://localhost:1" })
@Import({ TestJwtDecoderConfiguration.class, StatementCountSeed.class })
@Tag("spring")
class CacheUnavailableTest {

    @Autowired private MockMvc            mvc;
    @Value("${server.servlet.context-path}")
    private String contextPath;
    @Autowired private StatementCountSeed seed;

    @Test
    void readsAndWritesWithoutValkey()
            throws Exception {
        final Map<String, UUID> ids = this.seed.store();

        this.send(ids, "PATCH", "{\"name\":\"Renamed school\"}").andExpect(status().isNoContent());

        this.send(ids, "GET", null).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Renamed school"));
    }

    private ResultActions send(final Map<String, UUID> ids, final String method, final String body)
            throws Exception {
        return this.mvc.perform(ApiRequests.of(this.contextPath, "admin", method, "/schools/{school}",
                                               body, ids));
    }

}
