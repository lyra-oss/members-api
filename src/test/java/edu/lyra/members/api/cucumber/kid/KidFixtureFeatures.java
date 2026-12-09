package edu.lyra.members.api.cucumber.kid;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.InstancioSupport;
import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import edu.lyra.members.api.cucumber.TestSecurityContext;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import org.instancio.Instancio;
import org.springframework.beans.factory.annotation.Autowired;

import static org.instancio.Select.field;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

public class KidFixtureFeatures
        extends AbstractResourceFeatures {

    @Autowired
    private KidRepository kidRepository;

    @Autowired
    private AdultRepository adultRepository;

    @Autowired
    private ClassroomRepository classroomRepository;

    @Given("the following kids exist:")
    public void theFollowingKidsExist(final DataTable table) {
        final List<Map<String, String>> rows = table.asMaps(String.class, String.class);
        for(final Map<String, String> row : rows) {
            this.aKidExists(row.get("name"), row.get("surname"), row.get("birthdate"), row.get("parent"));
        }
    }

    private void aKidExists(final String name, final String surname, final String birthdate, final String parentName) {
        //@formatter:off
        final Kid kid = InstancioSupport.ignoringAuditableFields(
                        Instancio.of(Kid.class)
                                 .ignore(field(Kid.class, "id"))
                                 .ignore(field(Kid.class, "classroomId")))
                .set(field(Kid.class, "name"), name)
                .set(field(Kid.class, "surname"), surname)
                .set(field(Kid.class, "birthdate"), LocalDate.parse(birthdate))
                .set(field(Kid.class, "parentId"), this.parent(parentName).getId())
                .create();
        //@formatter:on
        final Kid saved = TestSecurityContext.runAuthenticated(() -> this.kidRepository.save(kid));
        this.scenarioContext.putLocation("kid:" + name + " " + surname, "/v0/kids/" + saved.getId());
    }

    private Adult parent(final String key) {
        return this.adultRepository.findById(this.idOf("parent:" + key)).orElseThrow();
    }

    @Given("kid {string} {string} is enrolled in classroom for course {int} group {string}")
    public void kidIsEnrolledInClassroom(
            final String name,
            final String surname,
            final int course,
            final String group
    ) {
        final Kid kid = this.kid(name, surname);
        kid.setClassroomId(this.classroom(course, group).getId());
        TestSecurityContext.runAuthenticated(() -> this.kidRepository.save(kid));
    }

    private Kid kid(final String name, final String surname) {
        final String location = this.scenarioContext.getLocation("kid:" + name + " " + surname);
        final UUID   id       = UUID.fromString(location.substring(location.lastIndexOf('/') + 1));
        return this.kidRepository.findById(id).orElseThrow();
    }

    private Classroom classroom(final int course, final String group) {
        final String location = this.scenarioContext.getLocation("classroom:" + course + " " + group);
        final UUID   id       = UUID.fromString(location.substring(location.lastIndexOf('/') + 1));
        return this.classroomRepository.findById(id).orElseThrow();
    }

}
