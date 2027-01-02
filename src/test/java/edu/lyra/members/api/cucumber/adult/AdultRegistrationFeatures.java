package edu.lyra.members.api.cucumber.adult;

import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import edu.lyra.members.api.kid.domain.KidRepository;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.node.ObjectNode;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** What a parent or a teacher registers with: "my ..." is the caller's own, "the teacher's ..." a teacher's. */
public class AdultRegistrationFeatures
        extends AbstractResourceFeatures {

    private final ObjectNode body = OBJECT_MAPPER.createObjectNode();

    @Autowired
    private KidRepository kidRepository;

    @Before(order = - 10)
    public void cleanRepositories() {
        this.body.removeAll();
        this.kidRepository.deleteAll();
    }

    @Given("^(?:my|the teacher's) name is \"([^\"]*)\"$")
    public void nameIs(final String value) {
        this.body.put("name", value);
    }

    @Given("^(?:my|the teacher's) name is longer than 100 characters$")
    public void nameIsTooLong() {
        this.body.put("name", "a".repeat(101));
    }

    @Given("^(?:my|the teacher's) name contains only whitespace$")
    public void nameIsOnlyWhitespace() {
        this.body.put("name", "   ");
    }

    @Given("^(?:my|the teacher's) surname is \"([^\"]*)\"$")
    public void surnameIs(final String value) {
        this.body.put("surname", value);
    }

    @Given("^(?:my|the teacher's) surname is longer than 100 characters$")
    public void surnameIsTooLong() {
        this.body.put("surname", "b".repeat(101));
    }

    @Given("^(?:my|the teacher's) surname contains only whitespace$")
    public void surnameIsOnlyWhitespace() {
        this.body.put("surname", "   ");
    }

    @Given("^(?:my|the teacher's) e-mail address is \"([^\"]*)\"$")
    public void mailIs(final String value) {
        this.body.put("mail", value);
    }

    @Given("^(?:my|the teacher's) e-mail address is longer than 200 characters$")
    public void mailIsTooLong() {
        this.body.put("mail", "c".repeat(201) + "@example.com");
    }

    @Given("^(?:my|the teacher's) e-mail address contains only whitespace$")
    public void mailIsOnlyWhitespace() {
        this.body.put("mail", "   ");
    }

    @Given("^(?:my|the teacher's) (?:name|surname|e-mail address) is not provided$")
    public void aFieldIsNotProvided() {
        // Intentionally empty: the field is left unset in the request body
    }

    @When("I register as a parent")
    public void registerAsAParent()
            throws Exception {
        this.performWithBody(post(API_PATH + "/parents"), this.body);
    }

    @When("I register as a teacher")
    public void registerAsATeacher()
            throws Exception {
        this.performWithBody(post(API_PATH + "/teachers"), this.body);
    }

}
