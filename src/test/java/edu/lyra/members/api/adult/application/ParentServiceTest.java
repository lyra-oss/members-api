package edu.lyra.members.api.adult.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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

class ParentServiceTest
        extends ParentServiceFixture {

    @Test
    void findByIdReturnsEmptyWhenTheParentDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findByIdAndParentTrue(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.queries.findById(id));
    }

    @Test
    void findByIdReturnsTheViewWhenTheParentExists() {
        final UUID   id     = UUID.randomUUID();
        final Adult parent = aParent();
        when(this.adultRepository.findByIdAndParentTrue(id)).thenReturn(Optional.of(parent));
        assertEquals("Esteban", this.queries.findById(id).orElseThrow().name());
    }

    @Test
    void findAllReturnsAPageOfParents() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.adultRepository.findByParentTrue(Adult.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(aParent())));
        assertEquals("Esteban", this.queries.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void deleteReturnsFalseWhenTheParentDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findParentForUpdate(id)).thenReturn(Optional.empty());
        assertFalse(this.commands.delete(id));
    }

    @Test
    void deleteAuthorizesAndOnlyRemovesTheParentRole() {
        final Adult parent = aParent();
        parent.setTeacher(true);
        when(this.adultRepository.findParentForUpdate(parent.getId())).thenReturn(Optional.of(parent));
        assertTrue(this.commands.delete(parent.getId()));
        verify(this.policy).authorizeDelete(parent);
        verify(this.adultRepository).save(parent);
        verify(this.adultRepository, never()).delete(any());
        assertFalse(parent.isParent());
        assertTrue(parent.isTeacher());
    }

    @Test
    void deleteRemembersWhetherAnAdminRemovedTheRole() {
        final Adult parent = aParent();
        when(this.adultRepository.findParentForUpdate(parent.getId())).thenReturn(Optional.of(parent));
        authenticateAs(parent.getId());
        this.commands.delete(parent.getId());
        assertFalse(parent.isParentRevoked());
        authenticateAs(UUID.randomUUID(), "admin");
        this.commands.delete(parent.getId());
        assertTrue(parent.isParentRevoked());
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final UUID   id     = UUID.randomUUID();
        final Adult parent = aParent();
        when(this.adultRepository.findParentForUpdate(id)).thenReturn(Optional.of(parent));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(parent);
        assertThrows(AccessDeniedException.class, () -> this.commands.delete(id));
        verify(this.adultRepository, never()).save(any());
        assertTrue(parent.isParent());
    }

    @Test
    void readingAndListingAreRefusedWhenThePolicySaysSo() {
        final Adult parent = aParent();
        when(this.adultRepository.findByIdAndParentTrue(parent.getId())).thenReturn(Optional.of(parent));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeRead(parent);
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeListing();
        final UUID     id       = parent.getId();
        final Pageable pageable = PageRequest.of(0, 20);
        assertThrows(AccessDeniedException.class, () -> this.queries.findById(id));
        assertThrows(AccessDeniedException.class, () -> this.queries.findAll(pageable));
        verify(this.adultRepository, never()).findByParentTrue(any());
    }

}
