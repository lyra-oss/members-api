package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.config.security.RecordedLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdultSecurityEventsTest
        extends AdultServiceFixture {

    @RegisterExtension
    final RecordedLog log = RecordedLog.ofSecurityEvents();

    private UUID aStoredAdult(final Adult adult) {
        when(this.adultRepository.findById(adult.getId())).thenReturn(Optional.of(adult));
        return adult.getId();
    }

    @Test
    void aRoleThatIsGrantedIsWritten() {
        final UUID id = this.aStoredAdult(anAdult(UUID.randomUUID()));

        this.commands.grantParentRole(id);
        this.commands.grantTeacherRole(id);

        assertThat(this.log.messages()).hasSize(2);
        assertThat(this.log.messages().getFirst()).contains("role-granted role=PARENT person=" + id);
        assertThat(this.log.messages().getLast()).contains("role-granted role=TEACHER person=" + id);
    }

    @Test
    void aRoleThatTheAdultHasAlreadyIsNoChange() {
        final Adult adult = anAdult(UUID.randomUUID());
        adult.setParent(true);
        adult.setTeacher(true);
        final UUID id = this.aStoredAdult(adult);

        this.commands.grantParentRole(id);
        this.commands.grantTeacherRole(id);

        assertThat(this.log.messages()).isEmpty();
    }

    @Test
    void aRoleThatIsRevokedIsWritten() {
        final Adult adult = aTeacher();
        final UUID  id    = adult.getId();
        when(this.adultRepository.findParentForUpdate(id)).thenReturn(Optional.of(adult));
        when(this.adultRepository.findTeacherForUpdate(id)).thenReturn(Optional.of(adult));

        this.commands.revokeParentRole(id);
        this.commands.revokeTeacherRole(id);

        assertThat(this.log.messages()).hasSize(2);
        assertThat(this.log.messages().getFirst()).contains("role-removed role=PARENT person=" + id);
        assertThat(this.log.messages().getLast()).contains("role-removed role=TEACHER person=" + id);
    }

}
