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

class ParentWriteServiceTest
        extends ParentServiceFixture {

    @Test
    void registerUsesTheExistingAdultWhenTheAuthenticatedSubjectIsAlreadyRegistered() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        final Adult existingAdult = Adult.builder().id(subject).name("Already").surname("Registered")
                                            .mail("already.registered@example.com").build();
        when(this.adultRepository.findById(subject)).thenReturn(Optional.of(existingAdult));
        when(this.adultRepository.save(any(Adult.class))).thenAnswer(inv -> inv.getArgument(0));
        final RegisterAdultCommand command = new RegisterAdultCommand("Esteban", "Cristóbal", "esteban.cristobal@example.com");
        final AdultView view = this.commands.register(command);
        assertEquals("Already", view.name());
        assertEquals("Registered", view.surname());
    }

    @Test
    void registerBuildsANewAdultUnderTheSubjectWhenNonePreviouslyExisted() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        when(this.adultRepository.findById(subject)).thenReturn(Optional.empty());
        when(this.adultRepository.save(any(Adult.class))).thenAnswer(inv -> inv.getArgument(0));
        final RegisterAdultCommand command = new RegisterAdultCommand("Esteban", "Cristóbal", "esteban.cristobal@example.com");
        final AdultView view = this.commands.register(command);
        assertEquals("Esteban", view.name());
        final ArgumentCaptor<Adult> saved = ArgumentCaptor.forClass(Adult.class);
        verify(this.adultRepository).save(saved.capture());
        assertEquals(subject, saved.getValue().getId());
        assertTrue(saved.getValue().isParent());
    }

    @Test
    void updateAuthorizesBeforeSaving() {
        final UUID   id     = UUID.randomUUID();
        final Adult parent = aParent();
        when(this.adultRepository.findByIdAndParentTrue(id)).thenReturn(Optional.of(parent));
        when(this.adultRepository.save(parent)).thenReturn(parent);
        final AdultView view =
                this.commands.update(id, new UpdateAdultCommand(null, "New surname", null)).orElseThrow();
        verify(this.policy).authorizeUpdate(parent);
        assertEquals("New surname", view.surname());
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final UUID   id     = UUID.randomUUID();
        final Adult parent = aParent();
        when(this.adultRepository.findByIdAndParentTrue(id)).thenReturn(Optional.of(parent));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(parent);
        final UpdateAdultCommand command = new UpdateAdultCommand(null, "New surname", null);
        assertThrows(AccessDeniedException.class, () -> this.commands.update(id, command));
        verify(this.adultRepository, never()).save(any());
    }

    @Test
    void registerFailsWhenTheSubjectIsAlreadyAParent() {
        final Adult parent = aParent();
        authenticateAs(parent.getId());
        when(this.adultRepository.findById(parent.getId())).thenReturn(Optional.of(parent));
        final RegisterAdultCommand command = new RegisterAdultCommand("Esteban", "Cristóbal", "esteban.cristobal@example.com");
        assertThrows(AlreadyRegisteredException.class, () -> this.commands.register(command));
        verify(this.adultRepository, never()).save(any());
    }

    @Test
    void registerIsRefusedWhenThePolicySaysSo() {
        final Adult adult = aParent();
        adult.setParent(false);
        authenticateAs(adult.getId());
        when(this.adultRepository.findById(adult.getId())).thenReturn(Optional.of(adult));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeRegistration(adult);
        final RegisterAdultCommand command = new RegisterAdultCommand("Someone", "Else", "someone@example.com");
        assertThrows(AccessDeniedException.class, () -> this.commands.register(command));
        assertFalse(adult.isParent());
        verify(this.adultRepository, never()).save(any());
    }

    @Test
    void updateReturnsEmptyWhenTheParentDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findByIdAndParentTrue(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.commands.update(id, new UpdateAdultCommand(null, "New surname", null)));
    }

}
