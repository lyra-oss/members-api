package edu.lyra.members.api.person.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.person.Role;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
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
class PersonServiceTest {

    private final PersonMapper mapper = Mappers.getMapper(PersonMapper.class);

    @Mock
    private PersonRepository personRepository;
    @Mock
    private RoleRevocation   roleRevocation;
    @Mock
    private PersonPolicy     policy;

    private PersonService service;

    @BeforeEach
    void setUp() {
        this.service = new PersonService(this.personRepository, this.mapper, this.roleRevocation, this.policy);
    }

    @Test
    void findByIdReturnsEmptyWhenThePersonDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findById(id));
    }

    @Test
    void findByIdReturnsTheModelWhenThePersonExists() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findById(id)).thenReturn(Optional.of(aPerson(id)));
        assertEquals("Esteban", this.service.findById(id).orElseThrow().name());
    }

    private static Person aPerson(final UUID id) {
        //@formatter:off
        return Person.builder().id(id)
                     .name("Esteban")
                     .surname("Cristóbal")
                     .mail("esteban.cristobal@example.com")
                     .build();
        //@formatter:on
    }

    @Test
    void grantParentRoleReturnsFalseWhenPersonMissing() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findById(id)).thenReturn(Optional.empty());
        assertFalse(this.service.grantParentRole(id));
        verify(this.personRepository, never()).save(any());
    }

    @Test
    void grantParentRoleFlagsThePersonAndKeepsTheTeacherRole() {
        final Person person = aPerson(UUID.randomUUID());
        person.setTeacher(true);
        when(this.personRepository.findById(person.getId())).thenReturn(Optional.of(person));
        assertTrue(this.service.grantParentRole(person.getId()));
        assertTrue(person.isParent());
        assertTrue(person.isTeacher());
        verify(this.personRepository).save(person);
    }

    @Test
    void grantTeacherRoleReturnsFalseWhenPersonMissing() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findById(id)).thenReturn(Optional.empty());
        assertFalse(this.service.grantTeacherRole(id));
        verify(this.personRepository, never()).save(any());
    }

    @Test
    void grantTeacherRoleFlagsThePersonAndKeepsTheParentRole() {
        final Person person = aPerson(UUID.randomUUID());
        person.setParent(true);
        when(this.personRepository.findById(person.getId())).thenReturn(Optional.of(person));
        assertTrue(this.service.grantTeacherRole(person.getId()));
        assertTrue(person.isTeacher());
        assertTrue(person.isParent());
        verify(this.personRepository).save(person);
    }

    @Test
    void findAllReturnsAPageOfPersons() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.personRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(aPerson(UUID.randomUUID()))));
        assertEquals("Esteban", this.service.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void revokeParentRoleReturnsFalseWhenNotAParent() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findByIdAndParentTrue(id)).thenReturn(Optional.empty());
        assertFalse(this.service.revokeParentRole(id));
    }

    @Test
    void revokeParentRoleAsksTheGuardsAndOnlyClearsTheParentFlag() {
        final Person person = aPerson(UUID.randomUUID());
        person.setParent(true);
        person.setTeacher(true);
        when(this.personRepository.findByIdAndParentTrue(person.getId())).thenReturn(Optional.of(person));
        assertTrue(this.service.revokeParentRole(person.getId()));
        verify(this.roleRevocation).verify(person.getId(), Role.PARENT);
        assertFalse(person.isParent());
        assertTrue(person.isTeacher());
        verify(this.personRepository).save(person);
        verify(this.personRepository, never()).delete(any());
    }

    @Test
    void revokeTeacherRoleReturnsFalseWhenNotATeacher() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.empty());
        assertFalse(this.service.revokeTeacherRole(id));
    }

    private static Person aTeacher() {
        final Person person = aPerson(UUID.randomUUID());
        person.setTeacher(true);
        return person;
    }

    @Test
    void revokeTeacherRoleAsksTheGuardsAndOnlyClearsTheTeacherFlag() {
        final Person person = aTeacher();
        person.setParent(true);
        when(this.personRepository.findByIdAndTeacherTrue(person.getId())).thenReturn(Optional.of(person));
        assertTrue(this.service.revokeTeacherRole(person.getId()));
        verify(this.roleRevocation).verify(person.getId(), Role.TEACHER);
        assertFalse(person.isTeacher());
        assertTrue(person.isParent());
        verify(this.personRepository).save(person);
        verify(this.personRepository, never()).delete(any());
    }

    @Test
    void revokingARoleAGuardRefusesChangesNothing() {
        final Person person = aTeacher();
        final UUID   id     = person.getId();
        when(this.personRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.of(person));
        doThrow(new IllegalStateException("still referenced")).when(this.roleRevocation).verify(id, Role.TEACHER);
        assertThrows(IllegalStateException.class, () -> this.service.revokeTeacherRole(id));
        verify(this.personRepository, never()).save(any());
        assertTrue(person.isTeacher());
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
        verifyNoInteractions(this.personRepository, this.roleRevocation);
    }

}
