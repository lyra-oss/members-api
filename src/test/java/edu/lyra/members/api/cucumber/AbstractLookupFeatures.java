package edu.lyra.members.api.cucumber;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import tools.jackson.databind.JsonNode;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The steps that read resources. A resource is known by its key in the scenario, such as "school:Gloria Fuertes". */
public abstract class AbstractLookupFeatures
        extends AbstractResourceFeatures {

    protected void requestPage(final String collection, final int size, final int page)
            throws Exception {
        this.perform(get(API_PATH + "/" + collection).queryParam("size", String.valueOf(size))
                                                     .queryParam("page", String.valueOf(page)));
    }

    // The body of the last response, which must be a success.
    protected JsonNode body()
            throws Exception {
        return OBJECT_MAPPER.readTree(this.scenarioContext.getResultActions().andExpect(status().isOk())
                                                          .andReturn().getResponse().getContentAsString());
    }

    protected static Optional<JsonNode> linkedTo(final JsonNode items, final String location) {
        return items.valueStream()
                    .filter(item -> item.path("_links").path("self").path("href").asString().endsWith(location))
                    .findFirst();
    }

    // The items are those of the rows and no other, and each has the values that its row gives for the fields.
    protected void assertListsExactly(final JsonNode items, final String collection,
                                      final List<Map<String, String>> rows,
                                      final Function<Map<String, String>, String> key, final String... fields) {
        assertEquals(rows.size(), items.size(),
                     "Expected %s list to contain exactly %d".formatted(collection, rows.size()));
        for(final Map<String, String> row : rows) {
            final Optional<JsonNode> item = linkedTo(items, this.scenarioContext.getLocation(key.apply(row)));
            assertTrue(item.isPresent(), "Expected %s list to include %s".formatted(collection, key.apply(row)));
            for(final String field : fields) {
                assertEquals(row.get(field), item.orElseThrow().path(field).asString());
            }
        }
    }

    protected void assertReceived(final String key)
            throws Exception {
        final String selfLink = this.body().path("_links").path("self").path("href").asString();
        final String location = this.scenarioContext.getLocation(key);
        assertTrue(selfLink.endsWith(location), "Expected link %s to match %s".formatted(selfLink, location));
    }

}
