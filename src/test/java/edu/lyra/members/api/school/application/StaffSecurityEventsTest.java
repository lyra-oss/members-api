package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.RecordedLog;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.StaffMember;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StaffSecurityEventsTest
        extends SchoolServiceFixture {

    @RegisterExtension
    final RecordedLog log = RecordedLog.ofSecurityEvents();

    private final School school  = aSchool("Gloria Fuertes");
    private final UUID   teacher = UUID.randomUUID();

    private void assigning() {
        when(this.repository.findById(this.school.getId())).thenReturn(Optional.of(this.school));
        when(this.adultDirectory.lockIfTeacher(this.teacher)).thenReturn(true);
    }

    private void worksAt(final School workplace) {
        when(this.staffMemberRepository.findForUpdate(this.teacher))
                .thenReturn(Optional.of(StaffMember.builder().id(this.teacher).school(workplace).build()));
    }

    private String entry(final String event, final School over) {
        return "Security event: %s role=SCHOOL_TEACHER person=%s over=%s".formatted(event, this.teacher, over.getId());
    }

    @Test
    void aTeacherWhoJoinsAStaffIsWritten() {
        this.assigning();

        this.staffCommands.assignTeacher(this.school.getId(), this.teacher);

        assertThat(this.log.messages()).singleElement().asString()
                                       .startsWith(this.entry("role-granted", this.school));
    }

    @Test
    void aTeacherWhoMovesLeavesOneStaffAndJoinsTheOther() {
        final School former = aSchool("Miguel Hernández");
        this.assigning();
        this.worksAt(former);

        this.staffCommands.assignTeacher(this.school.getId(), this.teacher);

        assertThat(this.log.messages()).hasSize(2);
        assertThat(this.log.messages().getFirst()).startsWith(this.entry("role-removed", former));
        assertThat(this.log.messages().getLast()).startsWith(this.entry("role-granted", this.school));
    }

    @Test
    void aTeacherWhoAlreadyWorksThereIsNoChange() {
        this.assigning();
        this.worksAt(this.school);

        this.staffCommands.assignTeacher(this.school.getId(), this.teacher);

        assertThat(this.log.messages()).isEmpty();
    }

    @Test
    void aTeacherWhoLeavesAStaffIsWritten() {
        this.worksAt(this.school);

        this.staffCommands.unassignTeacher(this.school.getId(), this.teacher);

        assertThat(this.log.messages()).singleElement().asString()
                                       .startsWith(this.entry("role-removed", this.school));
    }

}
