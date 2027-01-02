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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassroomTeacherSecurityEventsTest
        extends ClassroomServiceFixture {

    @RegisterExtension
    final RecordedLog log = RecordedLog.ofSecurityEvents();

    private final School    school    = aSchool();
    private final Classroom classroom = aClassroom(this.school);

    private UUID found() {
        when(this.classroomRepository.findById(this.classroom.getId())).thenReturn(Optional.of(this.classroom));
        return this.classroom.getId();
    }

    private String entry(final String event, final UUID teacher) {
        return "Security event: %s role=CLASSROOM_TEACHER person=%s over=%s".formatted(event, teacher,
                                                                                       this.classroom.getId());
    }

    @Test
    void aTeacherWhoJoinsAClassroomIsWritten() {
        final UUID teacher = this.aTeacherAt(this.school);

        this.staffCommands.addTeacher(this.found(), teacher);

        assertThat(this.log.messages()).singleElement().asString().startsWith(this.entry("role-granted", teacher));
    }

    @Test
    void aTeacherWhoIsAlreadyOnItIsNoChange() {
        final UUID teacher = this.aTeacherAt(this.school);
        this.classroom.getTeacherIds().add(teacher);

        this.staffCommands.addTeacher(this.found(), teacher);

        assertThat(this.log.messages()).isEmpty();
    }

    @Test
    void aTeacherWhoLeavesAClassroomIsWritten() {
        final UUID teacher = UUID.randomUUID();
        this.classroom.getTeacherIds().add(teacher);

        this.staffCommands.removeTeacher(this.found(), teacher);

        assertThat(this.log.messages()).singleElement().asString().startsWith(this.entry("role-removed", teacher));
    }

    @Test
    void theTeachersOfADeletedClassroomLoseIt() {
        final UUID teacher = UUID.randomUUID();
        this.classroom.getTeacherIds().add(teacher);
        when(this.classroomRepository.findForUpdate(this.classroom.getId())).thenReturn(Optional.of(this.classroom));

        this.commands.delete(this.classroom.getId());

        assertThat(this.log.messages()).hasSize(2);
        assertThat(this.log.messages().getFirst()).startsWith(this.entry("role-removed", teacher));
        assertThat(this.log.messages().getLast()).contains("deleted type=CLASSROOM id=" + this.classroom.getId());
    }

}
