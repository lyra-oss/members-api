package edu.lyra.members.api.cucumber.teacher;

import java.util.UUID;

import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import io.cucumber.java.en.When;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

public class TeacherDeleteFeatures
        extends AbstractResourceFeatures {

    @When("I delete teacher {string} {string}")
    public void deleteTeacher(final String name, final String surname)
            throws Exception {
        this.perform(delete(this.scenarioContext.getLocation("teacher:" + name + " " + surname)));
    }

    @When("I delete a teacher that does not exist")
    public void deleteNonExistentTeacher()
            throws Exception {
        this.perform(delete(API_PATH + "/teachers/" + UUID.randomUUID()));
    }

}
