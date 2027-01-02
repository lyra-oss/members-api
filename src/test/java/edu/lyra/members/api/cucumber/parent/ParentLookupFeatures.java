package edu.lyra.members.api.cucumber.parent;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.cucumber.AbstractLookupFeatures;
import edu.lyra.members.api.cucumber.TestSecurityContext;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

public class ParentLookupFeatures
        extends AbstractLookupFeatures {

    @Autowired
    private AdultRepository adultRepository;

    @Given("the following parents exist:")
    public void theFollowingParentsExist(final DataTable table) {
        final List<Map<String, String>> rows = table.asMaps(String.class, String.class);
        for(final Map<String, String> row : rows) {
            this.parentExistsWithMail(row.get("name"), row.get("surname"), row.get("mail"));
        }
    }

    public void parentExistsWithMail(final String name, final String surname, final String mail) {
        final Adult parent = Adult.builder().id(UUID.randomUUID()).name(name).surname(surname).mail(mail)
                                    .parent(true).build();
        TestSecurityContext.runAuthenticated(() -> this.adultRepository.save(parent));
        this.scenarioContext.putLocation("parent:" + name + " " + surname, API_PATH + "/parents/" + parent.getId());
        this.scenarioContext.putLocation("adult:" + name + " " + surname, API_PATH + "/adults/" + parent.getId());
    }

    @When("I request the list of parents")
    public void requestParentList()
            throws Exception {
        this.perform(get(API_PATH + "/parents"));
    }

    @When("I request the list of parents with page size {int} and page number {int}")
    public void requestParentListPaged(final int size, final int page)
            throws Exception {
        this.requestPage("parents", size, page);
    }

    @When("I request parent {string} {string}")
    public void requestParent(final String name, final String surname)
            throws Exception {
        this.perform(get(this.scenarioContext.getLocation("parent:" + name + " " + surname)));
    }

    @When("I request a parent that does not exist")
    public void requestNonExistentParent()
            throws Exception {
        this.perform(get(API_PATH + "/parents/" + UUID.randomUUID()));
    }

    @Then("the list of parents contains exactly the following parents:")
    public void listOfParentsContainsExactly(final DataTable table)
            throws Exception {
        this.assertListsExactly(this.body().path("_embedded").path("parents"), "parent",
                                table.asMaps(String.class, String.class),
                                row -> "parent:" + row.get("name") + " " + row.get("surname"),
                                "name", "surname", "mail");
    }

    @Then("I receive the details of parent {string} {string}")
    public void receiveParentDetails(final String name, final String surname)
            throws Exception {
        this.assertReceived("parent:" + name + " " + surname);
    }

}
