package edu.lyra.members.api.cucumber.person;

import java.time.LocalDate;
import java.util.UUID;

import edu.lyra.members.api.config.InstancioSupport;
import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import edu.lyra.members.api.cucumber.TestSecurityContext;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.instancio.Instancio;
import org.springframework.beans.factory.annotation.Autowired;

import static org.instancio.Select.field;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class PersonRoleFeatures
        extends AbstractResourceFeatures {

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private StaffMemberRepository staffMemberRepository;

    @Autowired
    private KidRepository kidRepository;

    @Autowired
    private ClassroomRepository classroomRepository;

    @Autowired
    private SchoolRepository schoolRepository;

    @When("I make {string} {string} a parent")
    public void makeParent(final String name, final String surname)
            throws Exception {
        this.perform(put(this.personLocation(name, surname) + "/parent"));
    }

    private String personLocation(final String name, final String surname) {
        return this.scenarioContext.getLocation("person:" + name + " " + surname);
    }

    @When("I make {string} {string} a teacher")
    public void makeTeacher(final String name, final String surname)
            throws Exception {
        this.perform(put(this.personLocation(name, surname) + "/teacher"));
    }

    @When("I try to make a person that does not exist a parent")
    public void makeNonExistentPersonAParent()
            throws Exception {
        this.perform(put("/v0/persons/" + UUID.randomUUID() + "/parent"));
    }

    @When("I revoke {string} {string}'s parent role")
    public void revokeParent(final String name, final String surname)
            throws Exception {
        this.perform(delete(this.personLocation(name, surname) + "/parent"));
    }

    @When("I revoke {string} {string}'s teacher role")
    public void revokeTeacher(final String name, final String surname)
            throws Exception {
        this.perform(delete(this.personLocation(name, surname) + "/teacher"));
    }

    @Given("{string} {string} has been made a parent")
    public void hasBeenMadeParent(final String name, final String surname)
            throws Exception {
        this.performAsAdmin(put(this.personLocation(name, surname) + "/parent"), "parents.create");
        this.scenarioContext.putLocation("parent:" + name + " " + surname,
                                         "/v0/parents/" + this.idOf("person:" + name + " " + surname));
    }

    @Given("{string} {string} has been made a teacher")
    public void hasBeenMadeTeacher(final String name, final String surname)
            throws Exception {
        this.performAsAdmin(put(this.personLocation(name, surname) + "/teacher"), "teachers.create");
        this.scenarioContext.putLocation("teacher:" + name + " " + surname,
                                         "/v0/teachers/" + this.idOf("person:" + name + " " + surname));
    }

    @Given("{string} {string} has a kid named {string} {string} born on {string}")
    public void hasAKid(
            final String name,
            final String surname,
            final String kidName,
            final String kidSurname,
            final String birthdate
    ) {
        final UUID parentId = this.idOf("person:" + name + " " + surname);
        //@formatter:off
        final Kid kid = InstancioSupport.ignoringAuditableFields(
                        Instancio.of(Kid.class)
                                 .ignore(field(Kid.class, "id"))
                                 .ignore(field(Kid.class, "classroomId")))
                .set(field(Kid.class, "name"), kidName)
                .set(field(Kid.class, "surname"), kidSurname)
                .set(field(Kid.class, "birthdate"), LocalDate.parse(birthdate))
                .set(field(Kid.class, "parentId"), parentId)
                .create();
        //@formatter:on
        TestSecurityContext.runAuthenticated(() -> this.kidRepository.save(kid));
    }

    @Given("{string} {string} tutors a classroom")
    public void tutorsAClassroom(final String name, final String surname) {
        final UUID   teacherId = this.idOf("person:" + name + " " + surname);
        final UUID   schoolId  = this.staffMemberRepository.findById(teacherId).orElseThrow().getSchool().getId();
        final School school    = this.schoolRepository.findById(schoolId).orElseThrow();
        //@formatter:off
        final Classroom classroom = InstancioSupport.ignoringAuditableFields(
                        Instancio.of(Classroom.class)
                                 .ignore(field(Classroom.class, "id"))
                                 .ignore(field(Classroom.class, "teacherIds")))
                .set(field(Classroom.class, "course"), 3)
                .set(field(Classroom.class, "group"), "A")
                .set(field(Classroom.class, "school"), school)
                .set(field(Classroom.class, "tutorId"), teacherId)
                .create();
        //@formatter:on
        TestSecurityContext.runAuthenticated(() -> this.classroomRepository.save(classroom));
    }

    @Then("I receive a confirmation that the role has been successfully granted")
    public void roleGrantedOk()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isNoContent());
    }

    @Then("I receive a confirmation that the role has been successfully revoked")
    public void roleRevokedOk()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isNoContent());
    }

    @Then("{string} {string} holds the parent role")
    public void holdsParentRole(final String name, final String surname) {
        assertTrue(this.personRepository.existsByIdAndParentTrue(this.idOf("person:" + name + " " + surname)),
                   "Expected %s %s to hold the parent role".formatted(name, surname));
    }

    @Then("{string} {string} does not hold the parent role")
    public void doesNotHoldParentRole(final String name, final String surname) {
        assertFalse(this.personRepository.existsByIdAndParentTrue(this.idOf("person:" + name + " " + surname)),
                    "Expected %s %s not to hold the parent role".formatted(name, surname));
    }

    @Then("{string} {string} holds the teacher role")
    public void holdsTeacherRole(final String name, final String surname) {
        assertTrue(this.personRepository.findByIdAndTeacherTrue(this.idOf("person:" + name + " " + surname)).isPresent(),
                   "Expected %s %s to hold the teacher role".formatted(name, surname));
    }

    @Then("{string} {string} does not hold the teacher role")
    public void doesNotHoldTeacherRole(final String name, final String surname) {
        assertFalse(this.personRepository.findByIdAndTeacherTrue(this.idOf("person:" + name + " " + surname)).isPresent(),
                    "Expected %s %s not to hold the teacher role".formatted(name, surname));
    }

}
