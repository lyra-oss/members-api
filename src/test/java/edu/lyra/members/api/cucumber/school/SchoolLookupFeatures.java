package edu.lyra.members.api.cucumber.school;

import java.util.UUID;

import edu.lyra.members.api.cucumber.AbstractLookupFeatures;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import tools.jackson.databind.JsonNode;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

public class SchoolLookupFeatures
        extends AbstractLookupFeatures {

    @When("I request the list of schools")
    public void requestSchoolList()
            throws Exception {
        this.perform(get(API_PATH + "/schools"));
    }

    @When("I request the list of schools with page size {int} and page number {int}")
    public void requestSchoolListPaged(final int size, final int page)
            throws Exception {
        this.requestPage("schools", size, page);
    }

    @When("I request school {string}")
    public void requestSchool(final String name)
            throws Exception {
        this.perform(get(this.scenarioContext.getLocation("school:" + name)));
    }

    @When("I request a school that does not exist")
    public void requestNonExistentSchool()
            throws Exception {
        this.perform(get(API_PATH + "/schools/" + UUID.randomUUID()));
    }

    @Then("the list of schools contains exactly the following schools:")
    public void listOfSchoolsContainsExactly(final DataTable table)
            throws Exception {
        this.assertListsExactly(this.body().path("_embedded").path("schools"), "school",
                                table.asMaps(String.class, String.class),
                                row -> "school:" + row.get("name"),
                                "name");
    }

    @Then("I receive the details of school {string}")
    public void receiveSchoolDetails(final String name)
            throws Exception {
        this.assertReceived("school:" + name);
    }

}
