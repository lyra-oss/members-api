package edu.lyra.members.api.cucumber.teacher;

import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import io.cucumber.java.Before;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import tools.jackson.databind.node.ObjectNode;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

public class TeacherCreationFeatures
        extends AbstractResourceFeatures {

    private final ObjectNode body = OBJECT_MAPPER.createObjectNode();

    @Before
    public void resetBody() {
        this.body.removeAll();
    }

    @Given("the teacher's name is {string}")
    public void theTeachersNameIs(final String name) {
        this.body.put("name", name);
    }

    @Given("the teacher's name is longer than 100 characters")
    public void theTeachersNameTooLong() {
        this.body.put("name", "a".repeat(101));
    }

    @Given("the teacher's name is not provided")
    public void theTeachersNameNotProvided() {
        // Intentionally empty: the field is left unset in the request body
    }

    @Given("the teacher's name contains only whitespace")
    public void theTeachersNameContainsOnlyWhitespace() {
        this.body.put("name", "   ");
    }

    @And("the teacher's surname is {string}")
    public void theTeachersSurnameIs(final String surname) {
        this.body.put("surname", surname);
    }

    @And("the teacher's surname is longer than 100 characters")
    public void theTeachersSurnameTooLong() {
        this.body.put("surname", "b".repeat(101));
    }

    @And("the teacher's surname is not provided")
    public void theTeachersSurnameNotProvided() {
        // Intentionally empty: the field is left unset in the request body
    }

    @And("the teacher's surname contains only whitespace")
    public void theTeachersSurnameContainsOnlyWhitespace() {
        this.body.put("surname", "   ");
    }

    @And("the teacher's e-mail address is {string}")
    public void theTeachersEMailAddressIs(final String mail) {
        this.body.put("mail", mail);
    }

    @And("the teacher's e-mail address is longer than 200 characters")
    public void theTeachersEMailAddressTooLong() {
        this.body.put("mail", "c".repeat(201) + "@example.com");
    }

    @And("the teacher's e-mail address is not provided")
    public void theTeachersEMailAddressNotProvided() {
        // Intentionally empty: the field is left unset in the request body
    }

    @And("the teacher's e-mail address contains only whitespace")
    public void theTeachersEMailAddressContainsOnlyWhitespace() {
        this.body.put("mail", "   ");
    }

    @When("I register as a teacher")
    public void registerAsATeacher()
            throws Exception {
        this.performWithBody(post(API_PATH + "/teachers"), this.body);
    }

}
