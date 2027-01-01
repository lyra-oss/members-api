package edu.lyra.members.api.kid.application;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.Permission;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.exceptions.BirthdateNotInThePastException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static edu.lyra.members.api.config.security.TestAuthentication.authenticateWithoutAPerson;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class KidServiceTest
        extends KidServiceFixture {

    @Test
    void findByIdReturnsEmptyWhenTheKidDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.views.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.queries.findById(id));
    }

    @Test
    void findByIdReturnsTheViewWhenTheKidExists() {
        final UUID id  = UUID.randomUUID();
        final Kid  kid = aKid();
        when(this.views.findById(id)).thenReturn(Optional.of(this.mapper.toView(kid)));
        assertEquals("Alicia", this.queries.findById(id).orElseThrow().name());
    }

    @Test
    void createAssignsTheAuthenticatedParent() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        when(this.kidRepository.save(any(Kid.class))).thenAnswer(inv -> inv.getArgument(0));
        final CreateKidCommand command = new CreateKidCommand("Alicia", "Cristóbal", LocalDate.of(2019, 12, 12));
        final KidView          view    = this.commands.create(command);
        assertEquals("Alicia", view.name());
        final ArgumentCaptor<Kid> saved = ArgumentCaptor.forClass(Kid.class);
        verify(this.kidRepository).save(saved.capture());
        verify(this.policy).authorizeCreate(subject);
        assertEquals(subject, saved.getValue().getParentId());
    }

    @Test
    void createRefusesAKidWhoIsNotBornYet() {
        final LocalDate        tomorrow = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        final CreateKidCommand command  = new CreateKidCommand("Alicia", "Cristóbal", tomorrow);
        assertThrows(BirthdateNotInThePastException.class, () -> this.commands.create(command));
        verifyNoInteractions(this.kidRepository);
    }

    @Test
    void createSavesNothingWhenThePolicyRefuses() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        doThrow(new AccessDeniedException("Authenticated user cannot register this kid")).when(this.policy)
                .authorizeCreate(subject);
        final CreateKidCommand command = new CreateKidCommand("Alicia", "Cristóbal", LocalDate.of(2019, 12, 12));
        assertThrows(AccessDeniedException.class, () -> this.commands.create(command));
        verify(this.kidRepository, never()).save(any());
    }

    @Test
    void findAllReturnsEveryKidToAnAdmin() {
        final Pageable pageable = PageRequest.of(0, 20);
        authenticateAs(UUID.randomUUID(), "admin");
        final PageImpl<KidView> page = new PageImpl<>(List.of(this.mapper.toView(aKid())));
        when(this.views.findAll(Kid.ORDER.of(pageable))).thenReturn(page);
        assertEquals("Alicia", this.queries.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void findAllReturnsAParentTheirOwnKidsOnlyEvenIfTheyAlsoTeach() {
        final UUID     parentId = UUID.randomUUID();
        final Pageable pageable = PageRequest.of(0, 20);
        authenticateAs(parentId, "parent", "teacher");
        when(this.views.findByParentId(parentId, Kid.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(this.mapper.toView(aKid()))));
        assertEquals("Alicia", this.queries.findAll(pageable).getContent().getFirst().name());
        verify(this.views, never()).findAll(any(Pageable.class));
    }

    @Test
    void findAllRefusesAnUnauthenticatedCaller() {
        final Pageable pageable = PageRequest.of(0, 20);
        SecurityContextHolder.clearContext();
        assertThrows(AccessDeniedException.class, () -> this.queries.findAll(pageable));
        verifyNoInteractions(this.views);
    }

    @Test
    void findAllRefusesACallerWhoIsNoPerson() {
        final Pageable pageable = PageRequest.of(0, 20);
        authenticateWithoutAPerson(Permission.KIDS_READ);
        assertThrows(AccessDeniedException.class, () -> this.queries.findAll(pageable));
        verifyNoInteractions(this.views);
    }

    @Test
    void deleteReturnsFalseWhenTheKidDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.kidRepository.findById(id)).thenReturn(Optional.empty());
        assertFalse(this.commands.delete(id));
    }

    @Test
    void deleteAuthorizesBeforeDeleting() {
        final UUID id  = UUID.randomUUID();
        final Kid  kid = aKid();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        assertTrue(this.commands.delete(id));
        verify(this.policy).authorizeDelete(kid);
        verify(this.kidRepository).delete(kid);
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final UUID id  = UUID.randomUUID();
        final Kid  kid = aKid();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(kid);
        assertThrows(AccessDeniedException.class, () -> this.commands.delete(id));
        verify(this.kidRepository, never()).delete(any());
    }

}
