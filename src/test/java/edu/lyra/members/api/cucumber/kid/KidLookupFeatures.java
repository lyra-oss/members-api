package edu.lyra.members.api.cucumber.kid;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import edu.lyra.members.api.cucumber.AbstractLookupFeatures;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.JsonNode;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class KidLookupFeatures
        extends AbstractLookupFeatures {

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
                               .contextPath(this.contextPath))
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
        this.assertListsExactly(this.body().path("_embedded").path("kids"), "kid",
                                table.asMaps(String.class, String.class),
                                row -> "kid:" + row.get("name") + " " + row.get("surname"),
                                "name", "surname", "birthdate");
    }

    @Then("page {int} contains exactly the following kids:")
    public void pageContainsExactly(final int pageNumber, final DataTable table) {
        final JsonNode kids = this.kidPages.get(pageNumber).path("_embedded").path("kids");
        this.assertListsExactly(kids, "kid", table.asMaps(String.class, String.class),
                                row -> "kid:" + row.get("name") + " " + row.get("surname"),
                                "name", "surname", "birthdate");
    }

    @Then("I receive the details of kid {string} {string}")
    public void receiveKidDetails(final String name, final String surname)
            throws Exception {
        this.assertReceived("kid:" + name + " " + surname);
    }

}
