package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.exceptions.AlreadyRegisteredException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TeacherWriteServiceTest
        extends TeacherServiceFixture {

    @Test
    void registerFlagsTheExistingAdultOfTheSubjectAsATeacher() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        final Adult existing = Adult.builder().id(subject).name("Already").surname("Registered")
                                      .mail("already.registered@example.com").parent(true).build();
        when(this.adultRepository.findById(subject)).thenReturn(Optional.of(existing));
        when(this.adultRepository.save(existing)).thenReturn(existing);
        final AdultView view =
                this.commands.register(new RegisterAdultCommand("Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Already", view.name());
        assertEquals("Registered", view.surname());
        assertTrue(existing.isTeacher());
        assertTrue(existing.isParent());
    }

    @Test
    void registerBuildsANewAdultUnderTheSubjectWhenNonePreviouslyExisted() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        when(this.adultRepository.findById(subject)).thenReturn(Optional.empty());
        when(this.adultRepository.save(any(Adult.class))).thenAnswer(inv -> inv.getArgument(0));
        final AdultView view =
                this.commands.register(new RegisterAdultCommand("Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Marta", view.name());
        final ArgumentCaptor<Adult> saved = ArgumentCaptor.forClass(Adult.class);
        verify(this.adultRepository).save(saved.capture());
        assertEquals(subject, saved.getValue().getId());
        assertTrue(saved.getValue().isTeacher());
        assertFalse(saved.getValue().isParent());
    }

    @Test
    void registerFailsWhenTheSubjectIsAlreadyATeacher() {
        final Adult teacher = aTeacher();
        authenticateAs(teacher.getId());
        when(this.adultRepository.findById(teacher.getId())).thenReturn(Optional.of(teacher));
        final RegisterAdultCommand command = new RegisterAdultCommand("Marta", "Ibáñez", "marta.ibanez@example.com");
        assertThrows(AlreadyRegisteredException.class, () -> this.commands.register(command));
        verify(this.adultRepository, never()).save(any());
    }

    @Test
    void registerIsRefusedWhenThePolicySaysSo() {
        final Adult adult = aTeacher();
        adult.setTeacher(false);
        authenticateAs(adult.getId());
        when(this.adultRepository.findById(adult.getId())).thenReturn(Optional.of(adult));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeRegistration(adult);
        final RegisterAdultCommand command = new RegisterAdultCommand("Someone", "Else", "someone@example.com");
        assertThrows(AccessDeniedException.class, () -> this.commands.register(command));
        assertFalse(adult.isTeacher());
        verify(this.adultRepository, never()).save(any());
    }

    @Test
    void updateReturnsEmptyWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.commands.update(id, new UpdateAdultCommand(null, "New surname", null)));
    }

    @Test
    void updateAuthorizesBeforeSaving() {
        final Adult teacher = aTeacher();
        when(this.adultRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        when(this.adultRepository.save(teacher)).thenReturn(teacher);
        final AdultView view = this.commands
                .update(teacher.getId(), new UpdateAdultCommand(null, "New surname", null)).orElseThrow();
        verify(this.policy).authorizeUpdate(teacher);
        assertEquals("New surname", view.surname());
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final Adult teacher = aTeacher();
        when(this.adultRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(teacher);
        final UpdateAdultCommand command = new UpdateAdultCommand(null, "New surname", null);
        final UUID                id      = teacher.getId();
        assertThrows(AccessDeniedException.class, () -> this.commands.update(id, command));
        verify(this.adultRepository, never()).save(any());
    }

}
