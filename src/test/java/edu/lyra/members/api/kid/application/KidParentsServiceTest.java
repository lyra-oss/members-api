package edu.lyra.members.api.kid.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.kid.domain.Kid;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KidParentsServiceTest
        extends KidServiceFixture {

    @Test
    void findByParentReturnsEmptyWhenTheParentDoesNotExist() {
        final UUID parentId = UUID.randomUUID();
        when(this.adultDirectory.isParent(parentId)).thenReturn(false);
        assertEquals(Optional.empty(), this.associationsQueries.findByParent(parentId, PageRequest.of(0, 20)));
    }

    @Test
    void findByParentReturnsThePagedKids() {
        final UUID     parentId = UUID.randomUUID();
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.adultDirectory.isParent(parentId)).thenReturn(true);
        when(this.views.findByParentId(parentId, Kid.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(this.mapper.toView(aKid()))));
        assertEquals("Alicia",
                     this.associationsQueries.findByParent(parentId, pageable)
                             .orElseThrow().getContent().getFirst().name());
    }

    @Test
    void bindParentReturnsFalseWhenTheKidOrTheParentIsMissing() {
        final UUID parentId = UUID.randomUUID();
        final Kid  kid      = aKid();
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.empty()).thenReturn(Optional.of(kid));
        when(this.adultDirectory.lockIfParent(parentId)).thenReturn(false);
        assertFalse(this.associationsCommands.bindParent(parentId, kid.getId()));
        assertFalse(this.associationsCommands.bindParent(parentId, kid.getId()));
        verify(this.kidRepository, never()).save(any());
    }

    @Test
    void bindParentAuthorizesBeforeSaving() {
        final UUID parentId = UUID.randomUUID();
        final Kid  kid      = aKid();
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.of(kid));
        when(this.adultDirectory.lockIfParent(parentId)).thenReturn(true);
        assertTrue(this.associationsCommands.bindParent(parentId, kid.getId()));
        verify(this.associationsPolicy).authorizeBinding(kid, parentId);
        verify(this.kidRepository).save(kid);
        assertEquals(parentId, kid.getParentId());
    }

    @Test
    void readingIsRefusedWhenThePolicySaysSo() {
        final Kid  kid      = aKid();
        final UUID parentId = UUID.randomUUID();
        when(this.views.findById(kid.getId()))
                .thenReturn(Optional.of(this.mapper.toView(kid)));
        when(this.adultDirectory.isParent(parentId)).thenReturn(true);
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeRead(this.mapper.toView(kid));
        doThrow(new AccessDeniedException("nope")).when(this.associationsPolicy).authorizeParentListing(parentId);
        final UUID     id       = kid.getId();
        final Pageable pageable = PageRequest.of(0, 20);
        assertThrows(AccessDeniedException.class, () -> this.queries.findById(id));
        assertThrows(AccessDeniedException.class, () -> this.associationsQueries.findByParent(parentId, pageable));
        verify(this.views, never()).findByParentId(any(), any());
    }

}
