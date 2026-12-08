package edu.lyra.members.api.person.rest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.exceptions.ParentHasKidsException;
import edu.lyra.members.api.exceptions.TeacherAssignedToClassroomException;
import edu.lyra.members.api.exceptions.TeacherAssignedToSchoolException;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PersonAdapterTest {

    private final PersonMapper mapper = Mappers.getMapper(PersonMapper.class);

    @Mock
    private PersonRepository      personRepository;
    @Mock
    private StaffMemberRepository staffMemberRepository;
    @Mock
    private ClassroomRepository   classroomRepository;
    @Mock
    private KidRepository         kidRepository;

    private PersonAdapter adapter;

    @BeforeEach
    void setUp() {
        this.adapter = new PersonAdapter(this.personRepository, this.staffMemberRepository, this.classroomRepository,
                                         this.kidRepository, this.mapper);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void findByIdReturnsEmptyWhenThePersonDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.adapter.findById(id));
    }

    @Test
    void findByIdReturnsTheModelWhenThePersonExists() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findById(id)).thenReturn(Optional.of(aPerson(id)));
        assertEquals("Esteban", this.adapter.findById(id).orElseThrow().getName());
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
    void toModelAddsASelfLink() {
        final Person      person = aPerson(UUID.randomUUID());
        final PersonModel model  = this.adapter.toModel(person);
        assertEquals("Esteban", model.getName());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/persons/" + person.getId()));
    }

    @Test
    void grantParentRoleReturnsFalseWhenPersonMissing() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findById(id)).thenReturn(Optional.empty());
        assertFalse(this.adapter.grantParentRole(id));
        verify(this.personRepository, never()).save(any());
    }

    @Test
    void grantParentRoleFlagsThePersonAndKeepsTheTeacherRole() {
        final Person person = aPerson(UUID.randomUUID());
        person.setTeacher(true);
        when(this.personRepository.findById(person.getId())).thenReturn(Optional.of(person));
        assertTrue(this.adapter.grantParentRole(person.getId()));
        assertTrue(person.isParent());
        assertTrue(person.isTeacher());
        verify(this.personRepository).save(person);
    }

    @Test
    void grantTeacherRoleReturnsFalseWhenPersonMissing() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findById(id)).thenReturn(Optional.empty());
        assertFalse(this.adapter.grantTeacherRole(id));
        verify(this.personRepository, never()).save(any());
    }

    @Test
    void grantTeacherRoleFlagsThePersonAndKeepsTheParentRole() {
        final Person person = aPerson(UUID.randomUUID());
        person.setParent(true);
        when(this.personRepository.findById(person.getId())).thenReturn(Optional.of(person));
        assertTrue(this.adapter.grantTeacherRole(person.getId()));
        assertTrue(person.isTeacher());
        assertTrue(person.isParent());
        verify(this.personRepository).save(person);
    }

    @Test
    void findAllDelegatesToThePagedResourcesAssembler() {
        final Pageable     pageable = PageRequest.of(0, 20);
        final Page<Person> page     = new PageImpl<>(List.of(aPerson(UUID.randomUUID())));
        when(this.personRepository.findAll(pageable)).thenReturn(page);
        @SuppressWarnings("unchecked")
        final PagedResourcesAssembler<Person> pagedAssembler = mock(PagedResourcesAssembler.class);
        final PagedModel<PersonModel> expected = PagedModel.empty();
        when(pagedAssembler.toModel(page, this.adapter)).thenReturn(expected);
        assertEquals(expected, this.adapter.findAll(pageable, pagedAssembler));
    }

    @Test
    void revokeParentRoleReturnsFalseWhenNotAParent() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findByIdAndParentTrue(id)).thenReturn(Optional.empty());
        assertFalse(this.adapter.revokeParentRole(id));
    }

    @Test
    void revokeParentRoleRejectsWhenParentStillHasKids() {
        final Person person = aPerson(UUID.randomUUID());
        person.setParent(true);
        final UUID id = person.getId();
        when(this.personRepository.findByIdAndParentTrue(id)).thenReturn(Optional.of(person));
        when(this.kidRepository.countByParentId(id)).thenReturn(1L);
        assertThrows(ParentHasKidsException.class, () -> this.adapter.revokeParentRole(id));
        verify(this.personRepository, never()).save(any());
        assertTrue(person.isParent());
    }

    @Test
    void revokeParentRoleOnlyClearsTheParentFlagWhenChildless() {
        final Person person = aPerson(UUID.randomUUID());
        person.setParent(true);
        person.setTeacher(true);
        when(this.personRepository.findByIdAndParentTrue(person.getId())).thenReturn(Optional.of(person));
        assertTrue(this.adapter.revokeParentRole(person.getId()));
        assertFalse(person.isParent());
        assertTrue(person.isTeacher());
        verify(this.personRepository).save(person);
        verify(this.personRepository, never()).delete(any());
    }

    @Test
    void revokeTeacherRoleReturnsFalseWhenNotATeacher() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.empty());
        assertFalse(this.adapter.revokeTeacherRole(id));
    }

    @Test
    void revokeTeacherRoleRejectsWhenReferencedByAClassroom() {
        final Person person = aTeacher();
        final UUID   id     = person.getId();
        when(this.personRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.of(person));
        when(this.classroomRepository.existsByTutorIdOrTeacherIds(id)).thenReturn(true);
        assertThrows(TeacherAssignedToClassroomException.class, () -> this.adapter.revokeTeacherRole(id));
        verify(this.personRepository, never()).save(any());
        assertTrue(person.isTeacher());
    }

    private static Person aTeacher() {
        final Person person = aPerson(UUID.randomUUID());
        person.setTeacher(true);
        return person;
    }

    @Test
    void revokeTeacherRoleRejectsWhenStillAssignedToASchool() {
        final Person person = aTeacher();
        final UUID   id     = person.getId();
        when(this.personRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.of(person));
        when(this.staffMemberRepository.existsById(id)).thenReturn(true);
        assertThrows(TeacherAssignedToSchoolException.class, () -> this.adapter.revokeTeacherRole(id));
        verify(this.personRepository, never()).save(any());
        assertTrue(person.isTeacher());
    }

    @Test
    void revokeTeacherRoleOnlyClearsTheTeacherFlagWhenUnreferenced() {
        final Person person = aTeacher();
        person.setParent(true);
        when(this.personRepository.findByIdAndTeacherTrue(person.getId())).thenReturn(Optional.of(person));
        assertTrue(this.adapter.revokeTeacherRole(person.getId()));
        assertFalse(person.isTeacher());
        assertTrue(person.isParent());
        verify(this.personRepository).save(person);
        verify(this.personRepository, never()).delete(any());
    }

}
