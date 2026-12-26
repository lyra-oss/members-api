package edu.lyra.members.api.cucumber.parent;

import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import edu.lyra.members.api.kid.domain.KidRepository;
import io.cucumber.java.Before;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.node.ObjectNode;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

public class ParentCreationFeatures
        extends AbstractResourceFeatures {

    private final ObjectNode body = OBJECT_MAPPER.createObjectNode();

    @Autowired
    private KidRepository kidRepository;

    @Before(order = - 10)
    public void cleanRepositories() {
        this.body.removeAll();
        this.kidRepository.deleteAll();
    }

    @Given("my name is {string}")
    public void myNameIs(final String name) {
        this.body.put("name", name);
    }

    @Given("my name is longer than 100 characters")
    public void myNameTooLong() {
        this.body.put("name", "a".repeat(101));
    }

    @Given("my name is not provided")
    public void myNameNotProvided() {
        // Intentionally empty: the field is left unset in the request body
    }

    @Given("my name contains only whitespace")
    public void myNameContainsOnlyWhitespace() {
        this.body.put("name", "   ");
    }

    @And("my surname is {string}")
    public void mySurnameIs(final String surname) {
        this.body.put("surname", surname);
    }

    @And("my surname is longer than 100 characters")
    public void mySurnameTooLong() {
        this.body.put("surname", "b".repeat(101));
    }

    @And("my surname is not provided")
    public void mySurnameNotProvided() {
        // Intentionally empty: the field is left unset in the request body
    }

    @And("my surname contains only whitespace")
    public void mySurnameContainsOnlyWhitespace() {
        this.body.put("surname", "   ");
    }

    @And("my e-mail address is {string}")
    public void myEMailAddressIs(final String mail) {
        this.body.put("mail", mail);
    }

    @And("my e-mail address is longer than 200 characters")
    public void myEMailAddressTooLong() {
        this.body.put("mail", "c".repeat(201) + "@example.com");
    }

    @And("my e-mail address is not provided")
    public void myEMailAddressNotProvided() {
        // Intentionally empty: the field is left unset in the request body
    }

    @And("my e-mail address contains only whitespace")
    public void myEMailAddressContainsOnlyWhitespace() {
        this.body.put("mail", "   ");
    }

    @When("I register as a parent")
    public void registerAsAParent()
            throws Exception {
        this.performWithBody(post(API_PATH + "/parents"), this.body);
    }

}
