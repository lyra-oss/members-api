package edu.lyra.members.api.cucumber.parent;

import java.util.UUID;

import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import io.cucumber.java.en.When;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

public class ParentUpdateFeatures
        extends AbstractResourceFeatures {

    @When("I update parent {string} {string}'s surname to {string}")
    public void updateParentSurname(final String name, final String surname, final String newSurname)
            throws Exception {
        this.updateSurname(this.scenarioContext.getLocation("parent:" + name + " " + surname), newSurname);
    }

    @When("I update a parent that does not exist")
    public void updateNonExistentParent()
            throws Exception {
        this.updateSurname(API_PATH + "/parents/" + UUID.randomUUID(), "Doesn't matter");
    }

    @When("I bind kid {string} {string} to parent {string}")
    public void bindKidToParent(final String kidName, final String kidSurname, final String parentName)
            throws Exception {
        final String parentLocation = this.scenarioContext.getLocation("parent:" + parentName);
        final String kidLocation    = this.scenarioContext.getLocation("kid:" + kidName + " " + kidSurname);
        final String kidId          = kidLocation.substring(kidLocation.lastIndexOf('/') + 1);
        this.perform(put(parentLocation + "/kids/" + kidId));
    }

}
