package edu.lyra.members.api.cucumber.teacher;

import java.util.UUID;

import edu.lyra.members.api.cucumber.AbstractLookupFeatures;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import tools.jackson.databind.JsonNode;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

public class TeacherLookupFeatures
        extends AbstractLookupFeatures {

    @When("I request the list of teachers")
    public void requestTeacherList()
            throws Exception {
        this.perform(get(API_PATH + "/teachers"));
    }

    @When("I request the list of teachers with page size {int} and page number {int}")
    public void requestTeacherListPaged(final int size, final int page)
            throws Exception {
        this.requestPage("teachers", size, page);
    }

    @When("I request teacher {string} {string}")
    public void requestTeacher(final String name, final String surname)
            throws Exception {
        this.perform(get(this.scenarioContext.getLocation("teacher:" + name + " " + surname)));
    }

    @When("I request a teacher that does not exist")
    public void requestNonExistentTeacher()
            throws Exception {
        this.perform(get(API_PATH + "/teachers/" + UUID.randomUUID()));
    }

    @Then("the list of teachers contains exactly the following teachers:")
    public void listOfTeachersContainsExactly(final DataTable table)
            throws Exception {
        this.assertListsExactly(this.body().path("_embedded").path("teachers"), "teacher",
                                table.asMaps(String.class, String.class),
                                row -> "teacher:" + row.get("name") + " " + row.get("surname"),
                                "name", "surname", "mail");
    }

    @Then("I receive the details of teacher {string} {string}")
    public void receiveTeacherDetails(final String name, final String surname)
            throws Exception {
        this.assertReceived("teacher:" + name + " " + surname);
    }

}
