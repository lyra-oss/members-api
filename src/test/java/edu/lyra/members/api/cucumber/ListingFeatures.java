package edu.lyra.members.api.cucumber;

import java.util.ArrayList;
import java.util.List;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import io.cucumber.java.en.Then;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ListingFeatures
        extends AbstractResourceFeatures {

    @Autowired
    private AdultRepository adultRepository;

    @Then("the listing includes {string}")
    public void theListingIncludes(final String fullName)
            throws Exception {
        final List<String> names = this.listedNames();
        assertTrue(names.contains(fullName), "Expected %s among %s".formatted(fullName, names));
    }

    private List<String> listedNames()
            throws Exception {
        final String body = this.scenarioContext.getResultActions().andExpect(status().isOk()).andReturn()
                                                .getResponse().getContentAsString();
        final List<String> names = new ArrayList<>();
        OBJECT_MAPPER.readTree(body).path("_embedded").values()
                     .forEach(collection -> collection.values().forEach(item -> names.add(fullNameOf(item))));
        return names;
    }

    private static String fullNameOf(final JsonNode item) {
        return item.path("name").asString() + " " + item.path("surname").asString();
    }

    @Then("the listing does not include {string}")
    public void theListingDoesNotInclude(final String fullName)
            throws Exception {
        final List<String> names = this.listedNames();
        assertFalse(names.contains(fullName), "Did not expect %s among %s".formatted(fullName, names));
    }

    @Then("page {int} holds {int} of the {int} {word}")
    public void pageHolds(final int number, final int size, final int total, final String collection)
            throws Exception {
        final String   body = this.scenarioContext.getResultActions().andExpect(status().isOk()).andReturn()
                                                  .getResponse().getContentAsString();
        final JsonNode page = OBJECT_MAPPER.readTree(body);
        assertEquals(number, page.path("page").path("number").asInt());
        assertEquals(total, page.path("page").path("totalElements").asInt());
        assertEquals(size, page.path("_embedded").path(collection).size());
    }

    @Then("the account of {string} {string} keeps that name")
    public void theAccountKeepsThatName(final String name, final String surname) {
        final Adult adult = this.adultRepository.findById(this.idOf("adult:" + name + " " + surname)).orElseThrow();
        assertEquals(name, adult.getName());
        assertEquals(surname, adult.getSurname());
    }

    @Then("the response links {string} to {string}")
    public void theResponseLinks(final String relation, final String key)
            throws Exception {
        final String expected = this.scenarioContext.getLocation(key);
        final String body     = this.scenarioContext.getResultActions().andExpect(status().isOk()).andReturn()
                                                    .getResponse().getContentAsString();
        final String href     = OBJECT_MAPPER.readTree(body).path("_links").path(relation).path("href").asString();
        assertTrue(href.endsWith(expected), "Expected %s to end with %s".formatted(href, expected));
    }

    @Then("the response has no {string} link")
    public void theResponseHasNoLink(final String relation)
            throws Exception {
        final String body = this.scenarioContext.getResultActions().andExpect(status().isOk()).andReturn()
                                                .getResponse().getContentAsString();
        assertFalse(OBJECT_MAPPER.readTree(body).path("_links").has(relation),
                    "Unexpected %s link".formatted(relation));
    }

}
