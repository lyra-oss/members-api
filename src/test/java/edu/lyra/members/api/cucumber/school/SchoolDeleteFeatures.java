package edu.lyra.members.api.cucumber.school;

import java.util.UUID;

import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import io.cucumber.java.en.When;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

public class SchoolDeleteFeatures
        extends AbstractResourceFeatures {

    @When("I delete school {string}")
    public void deleteSchool(final String schoolName)
            throws Exception {
        this.perform(delete(this.scenarioContext.getLocation("school:" + schoolName)));
    }

    @When("I delete a school that does not exist")
    public void deleteNonExistentSchool()
            throws Exception {
        this.perform(delete(API_PATH + "/schools/" + UUID.randomUUID()));
    }

}
