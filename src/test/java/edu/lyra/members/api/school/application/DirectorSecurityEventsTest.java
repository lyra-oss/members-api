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
class DirectorSecurityEventsTest
        extends SchoolServiceFixture {

    @RegisterExtension
    final RecordedLog log = RecordedLog.ofSecurityEvents();

    private final School school = aSchool("Gloria Fuertes");

    private void directedBy(final UUID director) {
        this.school.setDirectorId(director);
        when(this.repository.findById(this.school.getId())).thenReturn(Optional.of(this.school));
    }

    @Test
    void aNewDirectorTakesTheRoleFromTheLastOne() {
        final UUID former = UUID.randomUUID();
        final UUID next   = UUID.randomUUID();
        this.directedBy(former);
        when(this.adultDirectory.lockIfTeacher(next)).thenReturn(true);
        when(this.staffMemberRepository.findForShare(next))
                .thenReturn(Optional.of(StaffMember.builder().id(next).school(this.school).build()));

        this.staffCommands.appointDirector(this.school.getId(), next);

        assertThat(this.log.messages()).hasSize(2);
        assertThat(this.log.messages().getFirst())
                .contains("role-removed role=DIRECTOR person=%s over=%s".formatted(former, this.school.getId()));
        assertThat(this.log.messages().getLast())
                .contains("role-granted role=DIRECTOR person=%s over=%s".formatted(next, this.school.getId()));
    }

    @Test
    void aDirectorWhoIsRemovedIsWritten() {
        final UUID former = UUID.randomUUID();
        this.directedBy(former);

        this.staffCommands.removeDirector(this.school.getId());

        assertThat(this.log.messages()).singleElement().asString()
                .contains("role-removed role=DIRECTOR person=%s over=%s".formatted(former, this.school.getId()));
    }

    @Test
    void aDeletedSchoolIsWritten() {
        this.directedBy(null);

        this.commands.delete(this.school.getId());

        assertThat(this.log.messages()).singleElement().asString()
                                       .contains("deleted type=SCHOOL id=" + this.school.getId());
    }

}
