package edu.lyra.members.api.cucumber;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.InstancioSupport;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import org.instancio.Instancio;
import org.springframework.beans.factory.annotation.Autowired;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.instancio.Select.field;

public class EntityFixtures {

    @Autowired
    private SchoolRepository schoolRepository;

    @Autowired
    private ClassroomRepository classroomRepository;

    @Autowired
    private StaffMemberRepository staffMemberRepository;

    @Autowired
    private AdultRepository adultRepository;

    @Autowired
    private ScenarioContext scenarioContext;

    @Before(order = 0)
    public void cleanSchools() {
        this.classroomRepository.deleteAll();
        this.staffMemberRepository.deleteAll();
        this.schoolRepository.deleteAll();
    }

    @Before(order = 20000)
    public void cleanAdults() {
        this.adultRepository.deleteAll();
    }

    @Given("the following schools exist:")
    public void theFollowingSchoolsExist(final DataTable table) {
        final List<Map<String, String>> rows = table.asMaps(String.class, String.class);
        for(final Map<String, String> row : rows) {
            this.aSchoolNamedExists(row.get("name"));
        }
    }

    @Given("a school named {string} exists")
    public void aSchoolNamedExists(final String name) {
        final School saved = TestSecurityContext.runAuthenticated(() -> this.schoolRepository.save(newSchool(name)));
        this.scenarioContext.putLocation("school:" + name, API_PATH + "/schools/" + saved.getId());
    }

    public static School newSchool(final String name) {
        //@formatter:off
        return InstancioSupport.ignoringAuditableFields(
                        Instancio.of(School.class)
                                 .ignore(field(School.class, "id")))
                .set(field(School.class, "name"), name)
                .create();
        //@formatter:on
    }

    @Given("the following classrooms exist at school {string}:")
    public void theFollowingClassroomsExistAtSchool(final String schoolName, final DataTable table) {
        final List<Map<String, String>> rows = table.asMaps(String.class, String.class);
        for(final Map<String, String> row : rows) {
            this.aClassroomExistsAtSchool(Integer.parseInt(row.get("course")), row.get("group"), schoolName);
        }
    }

    @Given("a classroom for course {int} group {string} exists at school {string}")
    public void aClassroomExistsAtSchool(final int course, final String group, final String schoolName) {
        //@formatter:off
        final Classroom classroom = InstancioSupport.ignoringAuditableFields(
                        Instancio.of(Classroom.class).ignore(field(Classroom.class, "id"))
                                 .ignore(field(Classroom.class, "tutorId"))
                                 .ignore(field(Classroom.class, "teacherIds")))
                .set(field(Classroom.class, "course"), course)
                .set(field(Classroom.class, "group"), group)
                .set(field(Classroom.class, "school"), this.school(schoolName)).create();
        //@formatter:on
        final Classroom saved = TestSecurityContext.runAuthenticated(() -> this.classroomRepository.save(classroom));
        this.scenarioContext.putLocation("classroom", API_PATH + "/classrooms/" + saved.getId());
        this.scenarioContext.putLocation("classroom:" + course + " " + group,
                                         API_PATH + "/classrooms/" + saved.getId());
    }

    private School school(final String name) {
        final String location = this.scenarioContext.getLocation("school:" + name);
        final UUID id = UUID.fromString(location.substring(location.lastIndexOf('/') + 1));
        return this.schoolRepository.findById(id).orElseThrow();
    }

    @Given("the following teachers exist at school {string}:")
    public void theFollowingTeachersExistAtSchool(final String schoolName, final DataTable table) {
        final List<Map<String, String>> rows = table.asMaps(String.class, String.class);
        for(final Map<String, String> row : rows) {
            this.aTeacherExistsAtSchool(row.get("name"), row.get("surname"), schoolName, row.get("mail"));
        }
    }

    @Given("a teacher named {string} {string} exists at school {string} with e-mail {string}")
    public void aTeacherExistsAtSchool(
            final String name,
            final String surname,
            final String schoolName,
            final String mail
    ) {
        final Adult teacher = Adult.builder().id(UUID.randomUUID()).name(name).surname(surname).mail(mail)
                                     .teacher(true).build();
        TestSecurityContext.runAuthenticated(() -> {
            this.adultRepository.save(teacher);
            return this.staffMemberRepository.save(
                    StaffMember.builder().id(teacher.getId()).school(this.school(schoolName)).build());
        });
        this.scenarioContext.putLocation("teacher:" + name + " " + surname, API_PATH + "/teachers/" + teacher.getId());
        this.scenarioContext.putLocation("adult:" + name + " " + surname, API_PATH + "/adults/" + teacher.getId());
    }

    @Given("an adult named {string} {string} exists with e-mail {string}")
    public void anAdultExists(final String name, final String surname, final String mail) {
        final Adult adult = Adult.builder().id(UUID.randomUUID()).name(name).surname(surname).mail(mail).build();
        final Adult saved  = TestSecurityContext.runAuthenticated(() -> this.adultRepository.save(adult));
        this.scenarioContext.putLocation("adult:" + name + " " + surname, API_PATH + "/adults/" + saved.getId());
    }

}
