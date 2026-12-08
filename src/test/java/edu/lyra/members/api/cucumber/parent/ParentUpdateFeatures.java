package edu.lyra.members.api.cucumber.parent;

import java.time.LocalDate;
import java.util.UUID;

import edu.lyra.members.api.config.InstancioSupport;
import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import edu.lyra.members.api.cucumber.TestSecurityContext;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.instancio.Instancio;
import org.springframework.beans.factory.annotation.Autowired;

import static java.time.Month.DECEMBER;
import static org.instancio.Select.field;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

public class ParentUpdateFeatures
        extends AbstractResourceFeatures {

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private KidRepository kidRepository;

    @When("I update parent {string} {string}'s surname to {string}")
    public void updateParentSurname(final String name, final String surname, final String newSurname)
            throws Exception {
        this.updateSurname(this.scenarioContext.getLocation("parent:" + name + " " + surname), newSurname);
    }

    @When("I update a parent that does not exist")
    public void updateNonExistentParent()
            throws Exception {
        this.updateSurname("/v0/parents/" + UUID.randomUUID(), "Doesn't matter");
    }

    @Given("kid {string} {string} was created by parent {string} and is not yet bound to any parent")
    public void kidCreatedByParentUnbound(final String name, final String surname, final String creatorParentName) {
        final Person creator = this.parent(creatorParentName);
        //@formatter:off
        final Kid kid = InstancioSupport.ignoringAuditableFields(
                        Instancio.of(Kid.class)
                                 .ignore(field(Kid.class, "id")))
                .set(field(Kid.class, "name"), name)
                .set(field(Kid.class, "surname"), surname)
                .set(field(Kid.class, "birthdate"), LocalDate.of(2019, DECEMBER, 12))
                .set(field(Kid.class, "parentId"), (UUID) null)
                .set(field(Kid.class, "classroomId"), (UUID) null)
                .create();
        final Kid saved = TestSecurityContext.runAuthenticated(creator.getId(), () -> this.kidRepository.save(kid));
        //@formatter:on
        this.scenarioContext.putLocation("kid:" + name + " " + surname, "/v0/kids/" + saved.getId());
    }

    private Person parent(final String key) {
        return this.personRepository.findById(this.idOf("parent:" + key)).orElseThrow();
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
