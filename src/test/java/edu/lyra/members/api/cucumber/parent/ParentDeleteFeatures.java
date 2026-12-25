package edu.lyra.members.api.cucumber.parent;

import java.util.UUID;

import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import io.cucumber.java.en.When;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

public class ParentDeleteFeatures
        extends AbstractResourceFeatures {

    @When("I delete parent {string} {string}")
    public void deleteParent(final String name, final String surname)
            throws Exception {
        this.perform(delete(this.scenarioContext.getLocation("parent:" + name + " " + surname)));
    }

    @When("I delete a parent that does not exist")
    public void deleteNonExistentParent()
            throws Exception {
        this.perform(delete(API_PATH + "/parents/" + UUID.randomUUID()));
    }

}
