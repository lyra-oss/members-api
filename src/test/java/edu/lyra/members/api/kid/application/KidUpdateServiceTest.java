package edu.lyra.members.api.kid.application;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.exceptions.BirthdateNotInThePastException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class KidUpdateServiceTest
        extends KidServiceFixture {

    @Test
    void updateOnlyTakesABirthdateInThePast() {
        final UUID id  = UUID.randomUUID();
        final Kid  kid = aKid();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        final UpdateKidCommand today = new UpdateKidCommand(null, null, LocalDate.now(ZoneOffset.UTC), null, null);
        assertThrows(BirthdateNotInThePastException.class, () -> this.commands.update(id, today));
        verify(this.kidRepository, never()).save(any());
        when(this.kidRepository.save(kid)).thenReturn(kid);
        final LocalDate        yesterday = LocalDate.now(ZoneOffset.UTC).minusDays(1);
        final UpdateKidCommand past      = new UpdateKidCommand(null, null, yesterday, null, null);
        assertEquals(yesterday, this.commands.update(id, past).orElseThrow().birthdate());
    }

    @Test
    void updateKeepsTheLinksTheRequestDoesNotChange() {
        final UUID id          = UUID.randomUUID();
        final UUID parentId    = UUID.randomUUID();
        final UUID classroomId = UUID.randomUUID();
        final Kid  kid         = aKid();
        kid.setParentId(parentId);
        kid.setClassroomId(classroomId);
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        when(this.kidRepository.save(kid)).thenReturn(kid);
        final UpdateKidCommand command = new UpdateKidCommand(null, "New surname", null, null, null);
        assertEquals("New surname", this.commands.update(id, command).orElseThrow().surname());
        verify(this.policy).authorizeUpdate(kid, command);
        assertEquals(parentId, kid.getParentId());
        assertEquals(classroomId, kid.getClassroomId());
    }

    @Test
    void updateReturnsEmptyWhenTheKidDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.kidRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(),
                     this.commands.update(id, new UpdateKidCommand(null, "New surname", null, null, null)));
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final UUID id  = UUID.randomUUID();
        final Kid  kid = aKid();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        final UpdateKidCommand command = new UpdateKidCommand(null, null, null, UUID.randomUUID(), UUID.randomUUID());
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(kid, command);
        assertThrows(AccessDeniedException.class, () -> this.commands.update(id, command));
        // Authorized first: a caller who may not make the change neither probes nor locks what it names.
        verifyNoInteractions(this.adultDirectory, this.classroomDirectory);
        verify(this.kidRepository, never()).save(any());
    }

    @Test
    void updateResolvesAndAppliesANewParent() {
        final UUID id        = UUID.randomUUID();
        final Kid  kid       = aKid();
        final UUID newParent = UUID.randomUUID();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        when(this.adultDirectory.lockIfParent(newParent)).thenReturn(true);
        when(this.kidRepository.save(kid)).thenReturn(kid);
        final UpdateKidCommand command = new UpdateKidCommand(null, null, null, newParent, null);
        this.commands.update(id, command);
        verify(this.policy).authorizeUpdate(kid, command);
        assertEquals(newParent, kid.getParentId());
    }

    @Test
    void updateFailsWithAnUnresolvableReferenceWhenTheNewParentDoesNotExist() {
        final UUID id            = UUID.randomUUID();
        final Kid  kid           = aKid();
        final UUID unknownParent = UUID.randomUUID();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        when(this.adultDirectory.lockIfParent(unknownParent)).thenReturn(false);
        final UpdateKidCommand command = new UpdateKidCommand(null, null, null, unknownParent, null);
        assertThrows(UnresolvableReferenceException.class, () -> this.commands.update(id, command));
        verify(this.kidRepository, never()).save(any());
    }

    @Test
    void updateResolvesAndAppliesANewClassroom() {
        final UUID id           = UUID.randomUUID();
        final Kid  kid          = aKid();
        final UUID newClassroom = UUID.randomUUID();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        when(this.classroomDirectory.lockIfExists(newClassroom)).thenReturn(true);
        when(this.kidRepository.save(kid)).thenReturn(kid);
        final UpdateKidCommand command = new UpdateKidCommand(null, null, null, null, newClassroom);
        this.commands.update(id, command);
        verify(this.policy).authorizeUpdate(kid, command);
        assertEquals(newClassroom, kid.getClassroomId());
    }

    @Test
    void updateFailsWithAnUnresolvableReferenceWhenTheNewClassroomDoesNotExist() {
        final UUID id               = UUID.randomUUID();
        final Kid  kid              = aKid();
        final UUID unknownClassroom = UUID.randomUUID();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        when(this.classroomDirectory.lockIfExists(unknownClassroom)).thenReturn(false);
        final UpdateKidCommand command = new UpdateKidCommand(null, null, null, null, unknownClassroom);
        assertThrows(UnresolvableReferenceException.class, () -> this.commands.update(id, command));
        verify(this.kidRepository, never()).save(any());
    }

}
