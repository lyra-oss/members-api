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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdultServiceTest
        extends AdultServiceFixture {

    @Test
    void findByIdReturnsEmptyWhenTheAdultDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.views.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.queries.findById(id));
    }

    @Test
    void findByIdReturnsTheViewWhenTheAdultExists() {
        final UUID id = UUID.randomUUID();
        when(this.views.findById(id)).thenReturn(Optional.of(this.mapper.toView(anAdult(id))));
        assertEquals("Esteban", this.queries.findById(id).orElseThrow().name());
    }

    @Test
    void findAllReturnsAPageOfAdults() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.views.findAll(Adult.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(this.mapper.toView(anAdult(UUID.randomUUID())))));
        assertEquals("Esteban", this.queries.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void everyOperationIsRefusedBeforeTouchingAnythingUnlessThePolicyAllowsIt() {
        final UUID id = UUID.randomUUID();
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeAdministration();
        final Pageable pageable = PageRequest.of(0, 20);
        assertThrows(AccessDeniedException.class, () -> this.queries.findById(id));
        assertThrows(AccessDeniedException.class, () -> this.queries.findAll(pageable));
        assertThrows(AccessDeniedException.class, () -> this.commands.grantParentRole(id));
        assertThrows(AccessDeniedException.class, () -> this.commands.grantTeacherRole(id));
        assertThrows(AccessDeniedException.class, () -> this.commands.revokeParentRole(id));
        assertThrows(AccessDeniedException.class, () -> this.commands.revokeTeacherRole(id));
        verifyNoInteractions(this.adultRepository, this.views, this.roleRevocation);
    }

}
