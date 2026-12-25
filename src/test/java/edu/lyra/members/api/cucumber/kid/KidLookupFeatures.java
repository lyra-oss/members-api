package edu.lyra.members.api.cucumber.kid;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.JsonNode;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class KidLookupFeatures
        extends AbstractResourceFeatures {

    private final Map<Integer, JsonNode> kidPages = new HashMap<>();

    @When("I request the list of kids")
    public void requestKidList()
            throws Exception {
        this.perform(get(API_PATH + "/kids"));
    }

    @When("I request the list of kids with page size {int}")
    public void requestAllKidPages(final int size)
            throws Exception {
        this.kidPages.clear();
        int page = 0;
        int totalPages;
        do {
            final JsonNode body = this.requestKidPage(size, page);
            this.kidPages.put(page, body);
            totalPages = body.path("page").path("totalPages").asInt();
            page++;
        } while(page < totalPages);
    }

    private JsonNode requestKidPage(final int size, final int page)
            throws Exception {
        //@formatter:off
        final MockHttpServletResponse response = this.mvc.perform(
                get(API_PATH + "/kids").queryParam("size", String.valueOf(size))
                               .queryParam("page", String.valueOf(page))
                               .with(this.scenarioContext.getJwtProcessor())
                               .contextPath(this.apiBasePath.contextPath()))
                                                          .andExpect(status().isOk())
                                                          .andReturn().getResponse();
        //@formatter:on
        return OBJECT_MAPPER.readTree(response.getContentAsString());
    }

    @When("I request kid {string} {string}")
    public void requestKid(final String name, final String surname)
            throws Exception {
        this.perform(get(this.scenarioContext.getLocation("kid:" + name + " " + surname)));
    }

    @When("I request a kid that does not exist")
    public void requestNonExistentKid()
            throws Exception {
        this.perform(get(API_PATH + "/kids/" + UUID.randomUUID()));
    }

    @Then("the list of kids contains exactly the following kids:")
    public void listOfKidsContainsExactly(final DataTable table)
            throws Exception {
        //@formatter:off
        final MockHttpServletResponse response = this.scenarioContext.getResultActions()
                                                                     .andExpect(status().isOk())
                                                                     .andReturn().getResponse();
        final JsonNode kids = OBJECT_MAPPER.readTree(response.getContentAsString())
                                           .path("_embedded")
                                           .path("kids");
        //@formatter:on
        this.assertKidsMatch(kids, table.asMaps(String.class, String.class));
    }

    private void assertKidsMatch(final JsonNode kids, final List<Map<String, String>> rows) {
        assertEquals(rows.size(), kids.size(), "Expected kid list to contain exactly %d kids".formatted(rows.size()));
        for(final Map<String, String> row : rows) {
            final String name     = row.get("name");
            final String surname  = row.get("surname");
            final String location = this.scenarioContext.getLocation("kid:" + name + " " + surname);
            boolean      found    = false;
            for(final JsonNode kid : kids) {
                final String selfLink = kid.path("_links").path("self").path("href").asString();
                if(selfLink.endsWith(location)) {
                    found = true;
                    assertEquals(name, kid.path("name").asString());
                    assertEquals(surname, kid.path("surname").asString());
                    assertEquals(row.get("birthdate"), kid.path("birthdate").asString());
                    break;
                }
            }
            assertTrue(found, "Expected kid list to include %s %s".formatted(name, surname));
        }
    }

    @Then("page {int} contains exactly the following kids:")
    public void pageContainsExactly(final int pageNumber, final DataTable table) {
        final JsonNode kids = this.kidPages.get(pageNumber).path("_embedded").path("kids");
        this.assertKidsMatch(kids, table.asMaps(String.class, String.class));
    }

    @Then("I receive the details of kid {string} {string}")
    public void receiveKidDetails(final String name, final String surname)
            throws Exception {
        //@formatter:off
        final MockHttpServletResponse response = this.scenarioContext.getResultActions()
                                                                     .andExpect(status().isOk())
                                                                     .andReturn().getResponse();
        final String selfLink = OBJECT_MAPPER.readTree(response.getContentAsString())
                                             .path("_links")
                                             .path("self")
                                             .path("href")
                                             .asString();
        //@formatter:on
        final String location = this.scenarioContext.getLocation("kid:" + name + " " + surname);
        assertTrue(selfLink.endsWith(location), "Expected kid link %s to match %s".formatted(selfLink, location));
    }

}
