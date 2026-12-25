package edu.lyra.members.api.cucumber.classroom;

import java.util.UUID;

import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import io.cucumber.java.en.When;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

public class ClassroomDeleteFeatures
        extends AbstractResourceFeatures {

    @When("I delete the classroom")
    public void deleteClassroom()
            throws Exception {
        this.perform(delete(this.scenarioContext.getLocation("classroom")));
    }

    @When("I delete a classroom that does not exist")
    public void deleteNonExistentClassroom()
            throws Exception {
        this.perform(delete(API_PATH + "/classrooms/" + UUID.randomUUID()));
    }

}
