package edu.lyra.members.api.adult.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdultServiceTest {

    private final AdultMapper mapper = Mappers.getMapper(AdultMapper.class);

    @Mock
    private AdultRepository adultRepository;
    @Mock
    private RoleRevocation   roleRevocation;
    @Mock
    private AdultPolicy     policy;

    private AdultService service;

    @BeforeEach
    void setUp() {
        this.service = new AdultService(this.adultRepository, this.mapper, this.roleRevocation, this.policy);
    }

    @Test
    void findByIdReturnsEmptyWhenTheAdultDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findById(id));
    }

    @Test
    void findByIdReturnsTheViewWhenTheAdultExists() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findById(id)).thenReturn(Optional.of(anAdult(id)));
        assertEquals("Esteban", this.service.findById(id).orElseThrow().name());
    }

    private static Adult anAdult(final UUID id) {
        //@formatter:off
        return Adult.builder().id(id)
                     .name("Esteban")
                     .surname("Cristóbal")
                     .mail("esteban.cristobal@example.com")
                     .build();
        //@formatter:on
    }

    @Test
    void grantParentRoleReturnsFalseWhenAdultMissing() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findById(id)).thenReturn(Optional.empty());
        assertFalse(this.service.grantParentRole(id));
        verify(this.adultRepository, never()).save(any());
    }

    @Test
    void grantParentRoleFlagsTheAdultAndKeepsTheTeacherRole() {
        final Adult adult = anAdult(UUID.randomUUID());
        adult.setTeacher(true);
        when(this.adultRepository.findById(adult.getId())).thenReturn(Optional.of(adult));
        assertTrue(this.service.grantParentRole(adult.getId()));
        assertTrue(adult.isParent());
        assertTrue(adult.isTeacher());
        verify(this.adultRepository).save(adult);
    }

    @Test
    void grantTeacherRoleReturnsFalseWhenAdultMissing() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findById(id)).thenReturn(Optional.empty());
        assertFalse(this.service.grantTeacherRole(id));
        verify(this.adultRepository, never()).save(any());
    }

    @Test
    void grantTeacherRoleFlagsTheAdultAndKeepsTheParentRole() {
        final Adult adult = anAdult(UUID.randomUUID());
        adult.setParent(true);
        when(this.adultRepository.findById(adult.getId())).thenReturn(Optional.of(adult));
        assertTrue(this.service.grantTeacherRole(adult.getId()));
        assertTrue(adult.isTeacher());
        assertTrue(adult.isParent());
        verify(this.adultRepository).save(adult);
    }

    @Test
    void findAllReturnsAPageOfAdults() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.adultRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(anAdult(UUID.randomUUID()))));
        assertEquals("Esteban", this.service.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void revokeParentRoleReturnsFalseWhenNotAParent() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findParentForUpdate(id)).thenReturn(Optional.empty());
        assertFalse(this.service.revokeParentRole(id));
    }

    @Test
    void revokeParentRoleAsksTheGuardsAndOnlyClearsTheParentFlag() {
        final Adult adult = anAdult(UUID.randomUUID());
        adult.setParent(true);
        adult.setTeacher(true);
        when(this.adultRepository.findParentForUpdate(adult.getId())).thenReturn(Optional.of(adult));
        assertTrue(this.service.revokeParentRole(adult.getId()));
        verify(this.roleRevocation).verify(adult.getId(), Role.PARENT);
        assertFalse(adult.isParent());
        assertTrue(adult.isTeacher());
        verify(this.adultRepository).save(adult);
        verify(this.adultRepository, never()).delete(any());
    }

    @Test
    void revokeTeacherRoleReturnsFalseWhenNotATeacher() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findTeacherForUpdate(id)).thenReturn(Optional.empty());
        assertFalse(this.service.revokeTeacherRole(id));
    }

    private static Adult aTeacher() {
        final Adult adult = anAdult(UUID.randomUUID());
        adult.setTeacher(true);
        return adult;
    }

    @Test
    void revokeTeacherRoleAsksTheGuardsAndOnlyClearsTheTeacherFlag() {
        final Adult adult = aTeacher();
        adult.setParent(true);
        when(this.adultRepository.findTeacherForUpdate(adult.getId())).thenReturn(Optional.of(adult));
        assertTrue(this.service.revokeTeacherRole(adult.getId()));
        verify(this.roleRevocation).verify(adult.getId(), Role.TEACHER);
        assertFalse(adult.isTeacher());
        assertTrue(adult.isParent());
        verify(this.adultRepository).save(adult);
        verify(this.adultRepository, never()).delete(any());
    }

    @Test
    void revokingARoleAGuardRefusesChangesNothing() {
        final Adult adult = aTeacher();
        final UUID   id     = adult.getId();
        when(this.adultRepository.findTeacherForUpdate(id)).thenReturn(Optional.of(adult));
        doThrow(new IllegalStateException("still referenced")).when(this.roleRevocation).verify(id, Role.TEACHER);
        assertThrows(IllegalStateException.class, () -> this.service.revokeTeacherRole(id));
        verify(this.adultRepository, never()).save(any());
        assertTrue(adult.isTeacher());
    }

    @Test
    void everyOperationIsRefusedBeforeTouchingAnythingUnlessThePolicyAllowsIt() {
        final UUID id = UUID.randomUUID();
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeAdministration();
        final Pageable pageable = PageRequest.of(0, 20);
        assertThrows(AccessDeniedException.class, () -> this.service.findById(id));
        assertThrows(AccessDeniedException.class, () -> this.service.findAll(pageable));
        assertThrows(AccessDeniedException.class, () -> this.service.grantParentRole(id));
        assertThrows(AccessDeniedException.class, () -> this.service.grantTeacherRole(id));
        assertThrows(AccessDeniedException.class, () -> this.service.revokeParentRole(id));
        assertThrows(AccessDeniedException.class, () -> this.service.revokeTeacherRole(id));
        verifyNoInteractions(this.adultRepository, this.roleRevocation);
    }

}
