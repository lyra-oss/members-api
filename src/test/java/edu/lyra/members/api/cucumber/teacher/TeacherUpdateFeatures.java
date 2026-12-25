package edu.lyra.members.api.cucumber.teacher;

import java.util.UUID;

import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import io.cucumber.java.en.When;

import static edu.lyra.members.api.ApiRoot.API_PATH;

public class TeacherUpdateFeatures
        extends AbstractResourceFeatures {

    @When("I update teacher {string} {string}'s surname to {string}")
    public void updateTeacherSurname(final String name, final String surname, final String newSurname)
            throws Exception {
        this.updateSurname(this.scenarioContext.getLocation("teacher:" + name + " " + surname), newSurname);
    }

    @When("I update a teacher that does not exist")
    public void updateNonExistentTeacher()
            throws Exception {
        this.updateSurname(API_PATH + "/teachers/" + UUID.randomUUID(), "Doesn't matter");
    }

}
