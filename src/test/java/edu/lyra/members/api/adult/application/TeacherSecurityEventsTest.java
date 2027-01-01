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
class TeacherSecurityEventsTest
        extends TeacherServiceFixture {

    @RegisterExtension
    final RecordedLog log = RecordedLog.ofSecurityEvents();

    @Test
    void whoeverRegistersIsWrittenAsATeacher() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        when(this.adultRepository.save(any(Adult.class))).thenAnswer(call -> call.getArgument(0));

        this.commands.register(new RegisterAdultCommand("Ana", "Gil", "ana.gil@example.com"));

        assertThat(this.log.messages()).singleElement().asString()
                                       .contains("role-granted role=TEACHER person=" + subject)
                                       .doesNotContain("Ana", "Gil");
    }

    @Test
    void aDeletedTeacherIsWrittenAsHavingLostTheRole() {
        final Adult teacher = aTeacher();
        when(this.adultRepository.findTeacherForUpdate(teacher.getId())).thenReturn(Optional.of(teacher));

        this.commands.delete(teacher.getId());

        assertThat(this.log.messages()).singleElement().asString()
                                       .contains("role-removed role=TEACHER person=" + teacher.getId());
    }

}
