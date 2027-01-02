package edu.lyra.members.api.kid.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.RecordedLog;
import edu.lyra.members.api.kid.domain.Kid;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KidSecurityEventsTest
        extends KidServiceFixture {

    @RegisterExtension
    final RecordedLog log = RecordedLog.ofSecurityEvents();

    @Test
    void aDeletedKidIsWrittenByTheirIdAlone() {
        final Kid kid = aKid();
        kid.setParentId(UUID.randomUUID());
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.of(kid));

        this.commands.delete(kid.getId());

        assertThat(this.log.messages()).last().asString().contains("deleted type=KID id=" + kid.getId());
        assertThat(this.log.messages()).hasSize(2)
                .allSatisfy(entry -> assertThat(entry).doesNotContain(kid.getName(), kid.getSurname()));
    }

}
