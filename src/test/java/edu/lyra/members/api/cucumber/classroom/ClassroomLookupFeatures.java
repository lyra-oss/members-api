package edu.lyra.members.api.cucumber.classroom;

import java.util.UUID;

import edu.lyra.members.api.cucumber.AbstractLookupFeatures;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import tools.jackson.databind.JsonNode;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

public class ClassroomLookupFeatures
        extends AbstractLookupFeatures {

    @When("I request the list of classrooms")
    public void requestClassroomList()
            throws Exception {
        this.perform(get(API_PATH + "/classrooms"));
    }

    @When("I request the list of classrooms with page size {int} and page number {int}")
    public void requestClassroomListPaged(final int size, final int page)
            throws Exception {
        this.requestPage("classrooms", size, page);
    }

    @When("I request classroom for course {int} group {string}")
    public void requestClassroom(final int course, final String group)
            throws Exception {
        this.perform(get(this.scenarioContext.getLocation("classroom:" + course + " " + group)));
    }

    @When("I request a classroom that does not exist")
    public void requestNonExistentClassroom()
            throws Exception {
        this.perform(get(API_PATH + "/classrooms/" + UUID.randomUUID()));
    }

    @Then("the list of classrooms contains exactly the following classrooms:")
    public void listOfClassroomsContainsExactly(final DataTable table)
            throws Exception {
        this.assertListsExactly(this.body().path("_embedded").path("classrooms"), "classroom",
                                table.asMaps(String.class, String.class),
                                row -> "classroom:" + row.get("course") + " " + row.get("group"),
                                "course", "group");
    }

    @Then("I receive the details of classroom for course {int} group {string}")
    public void receiveClassroomDetails(final int course, final String group)
            throws Exception {
        this.assertReceived("classroom:" + course + " " + group);
    }

}
