package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.RecordedLog;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TutorSecurityEventsTest
        extends ClassroomServiceFixture {

    @RegisterExtension
    final RecordedLog log = RecordedLog.ofSecurityEvents();

    private final School    school    = aSchool();
    private final Classroom classroom = aClassroom(this.school);

    private UUID tutoredBy(final UUID tutor) {
        this.classroom.setTutorId(tutor);
        when(this.classroomRepository.findById(this.classroom.getId())).thenReturn(Optional.of(this.classroom));
        return this.classroom.getId();
    }

    private String entry(final String event, final UUID person, final UUID over) {
        return "Security event: %s role=TUTOR person=%s over=%s".formatted(event, person, over);
    }

    @Test
    void aNewTutorTakesTheRoleFromTheLastOne() {
        final UUID former = UUID.randomUUID();
        final UUID next   = this.aTeacherAt(this.school);
        final UUID id     = this.tutoredBy(former);

        this.staffCommands.setTutor(id, next);

        assertThat(this.log.messages()).hasSize(2);
        assertThat(this.log.messages().getFirst()).startsWith(this.entry("role-removed", former, id));
        assertThat(this.log.messages().getLast()).startsWith(this.entry("role-granted", next, id));
    }

    @Test
    void aTutorWhoIsRemovedIsWritten() {
        final UUID former = UUID.randomUUID();
        final UUID id     = this.tutoredBy(former);

        this.staffCommands.removeTutor(id);

        assertThat(this.log.messages()).singleElement().asString()
                                       .startsWith(this.entry("role-removed", former, id));
    }

    @Test
    void aClassroomThatIsCreatedWithATutorGivesTheRole() {
        final UUID tutor = this.aTeacherAt(this.school);
        final UUID id    = UUID.randomUUID();
        when(this.schoolRepository.findById(this.school.getId())).thenReturn(Optional.of(this.school));
        when(this.classroomRepository.save(any(Classroom.class))).thenAnswer(call -> {
            ReflectionTestUtils.setField(call.getArgument(0, Classroom.class), "id", id);
            return call.getArgument(0);
        });

        this.commands.create(new CreateClassroomCommand(3, "A", this.school.getId(), tutor));

        assertThat(this.log.messages()).singleElement().asString()
                                       .startsWith(this.entry("role-granted", tutor, id));
    }

    @Test
    void aDeletedClassroomIsWrittenAndSoIsItsTutorLosingTheRole() {
        final UUID former = UUID.randomUUID();
        final UUID id     = this.classroom.getId();
        this.classroom.setTutorId(former);
        when(this.classroomRepository.findForUpdate(id)).thenReturn(Optional.of(this.classroom));

        this.commands.delete(id);

        assertThat(this.log.messages()).hasSize(2);
        assertThat(this.log.messages().getFirst()).startsWith(this.entry("role-removed", former, id));
        assertThat(this.log.messages().getLast()).contains("deleted type=CLASSROOM id=" + id);
    }

}
