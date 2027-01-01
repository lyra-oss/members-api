package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.config.security.RecordedLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.junit.jupiter.MockitoExtension;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParentSecurityEventsTest
        extends ParentServiceFixture {

    @RegisterExtension
    final RecordedLog log = RecordedLog.ofSecurityEvents();

    @Test
    void whoeverRegistersIsWrittenAsAParent() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        when(this.adultRepository.save(any(Adult.class))).thenAnswer(call -> call.getArgument(0));

        this.commands.register(new RegisterAdultCommand("Ana", "Gil", "ana.gil@example.com"));

        assertThat(this.log.messages()).singleElement().asString()
                                       .contains("role-granted role=PARENT person=" + subject)
                                       .doesNotContain("Ana", "Gil");
    }

    @Test
    void aDeletedParentIsWrittenAsHavingLostTheRole() {
        final Adult parent = aParent();
        when(this.adultRepository.findParentForUpdate(parent.getId())).thenReturn(Optional.of(parent));

        this.commands.delete(parent.getId());

        assertThat(this.log.messages()).singleElement().asString()
                                       .contains("role-removed role=PARENT person=" + parent.getId());
    }

}
