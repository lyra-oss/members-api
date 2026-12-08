package edu.lyra.members.api.school.rest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.classroom.domain.Classroom;
import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SchoolAdapterTest {

    private final SchoolMapper        mapper = Mappers.getMapper(SchoolMapper.class);
    @Mock
    private       SchoolRepository    repository;
    @Mock
    private       StaffMemberRepository staffMemberRepository;
    @Mock
    private       PersonRepository    personRepository;
    @Mock
    private       ClassroomRepository classroomRepository;
    private       SchoolPolicy        policy;

    private SchoolAdapter adapter;

    @BeforeEach
    void setUp() {
        this.policy  = mock(SchoolPolicy.class);
        this.adapter = new SchoolAdapter(this.repository, this.staffMemberRepository, this.personRepository, this.classroomRepository, this.mapper,
                                         this.policy);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void toModelAddsASelfLink() {
        final School      school = aSchool("Gloria Fuertes");
        final SchoolModel model  = this.adapter.toModel(school);
        assertEquals("Gloria Fuertes", model.getName());
        final String href = model.getRequiredLink("self").getHref();
        assertTrue(href.endsWith("/schools/" + school.getId()), "unexpected href: " + href);
    }

    private static School aSchool(final String name) {
        final School school = new School();
        school.setName(name);
        ReflectionTestUtils.setField(school, "id", UUID.randomUUID());
        return school;
    }

    @Test
    void findByIdReturnsEmptyWhenTheSchoolDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.repository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.adapter.findById(id));
    }

    @Test
    void findByIdReturnsTheModelWhenTheSchoolExists() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        assertEquals("Gloria Fuertes", this.adapter.findById(id).orElseThrow().getName());
    }

    @Test
    void findAllDelegatesToThePagedResourcesAssembler() {
        final Pageable     pageable = PageRequest.of(0, 20);
        final Page<School> page     = new PageImpl<>(List.of(aSchool("Gloria Fuertes")));
        when(this.repository.findAll(pageable)).thenReturn(page);
        @SuppressWarnings("unchecked")
        final PagedResourcesAssembler<School> pagedAssembler = mock(PagedResourcesAssembler.class);
        final PagedModel<SchoolModel> expected = PagedModel.empty();
        when(pagedAssembler.toModel(page, this.adapter)).thenReturn(expected);
        assertEquals(expected, this.adapter.findAll(pageable, pagedAssembler));
    }

    @Test
    void createMapsAndSavesTheRequest() {
        final School saved = aSchool("Gloria Fuertes");
        when(this.repository.save(any(School.class))).thenReturn(saved);
        final SchoolModel model = this.adapter.create(new SchoolRequest("Gloria Fuertes"));
        assertEquals("Gloria Fuertes", model.getName());
    }

    @Test
    void updateReturnsEmptyWhenTheSchoolDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.repository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.adapter.update(id, new SchoolRequest("New name")));
    }

    @Test
    void updateAuthorizesBeforeSaving() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Old name");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        when(this.repository.save(school)).thenReturn(school);
        final SchoolModel model = this.adapter.update(id, new SchoolRequest("New name")).orElseThrow();
        verify(this.policy).authorizeUpdate(school);
        assertEquals("New name", model.getName());
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Old name");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(school);
        final SchoolRequest request = new SchoolRequest("New name");
        assertThrows(AccessDeniedException.class, () -> this.adapter.update(id, request));
        verify(this.repository, never()).save(any());
    }

    @Test
    void deleteReturnsFalseWhenTheSchoolDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.repository.findById(id)).thenReturn(Optional.empty());
        assertFalse(this.adapter.delete(id));
    }

    @Test
    void deleteAuthorizesBeforeDeleting() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        assertTrue(this.adapter.delete(id));
        verify(this.policy).authorizeDelete(school);
        verify(this.repository).delete(school);
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(school);
        assertThrows(AccessDeniedException.class, () -> this.adapter.delete(id));
        verify(this.repository, never()).delete(any());
    }

    @Test
    void findByTeacherReturnsEmptyWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.staffMemberRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.adapter.findByTeacher(id));
    }

    @Test
    void findByTeacherReturnsTheTeachersSchool() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.staffMemberRepository.findById(id))
                .thenReturn(Optional.of(StaffMember.builder().id(id).school(school).build()));
        assertEquals("Gloria Fuertes", this.adapter.findByTeacher(id).orElseThrow().getName());
    }

    @Test
    void findByClassroomReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.adapter.findByClassroom(id));
    }

    @Test
    void findByClassroomReturnsTheClassroomsSchool() {
        final UUID      id        = UUID.randomUUID();
        final School    school    = aSchool("Gloria Fuertes");
        final Classroom classroom = new Classroom();
        classroom.setSchool(school);
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        assertEquals("Gloria Fuertes", this.adapter.findByClassroom(id).orElseThrow().getName());
    }

    @Test
    void assignTeacherReturnsFalseWhenTheSchoolDoesNotExist() {
        final UUID schoolId = UUID.randomUUID();
        when(this.repository.findById(schoolId)).thenReturn(Optional.empty());
        assertFalse(this.adapter.assignTeacher(schoolId, UUID.randomUUID()));
        verify(this.staffMemberRepository, never()).save(any());
    }

    @Test
    void assignTeacherReturnsFalseWhenThePersonIsNotATeacher() {
        final School school = aSchool("Gloria Fuertes");
        final UUID   person = UUID.randomUUID();
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.personRepository.existsByIdAndTeacherTrue(person)).thenReturn(false);
        assertFalse(this.adapter.assignTeacher(school.getId(), person));
        verify(this.staffMemberRepository, never()).save(any());
    }

    @Test
    void assignTeacherAddsTheTeacherToTheStaff() {
        final School school  = aSchool("Gloria Fuertes");
        final UUID   teacher = UUID.randomUUID();
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.personRepository.existsByIdAndTeacherTrue(teacher)).thenReturn(true);
        when(this.staffMemberRepository.findById(teacher)).thenReturn(Optional.empty());
        assertTrue(this.adapter.assignTeacher(school.getId(), teacher));
        verify(this.policy).authorizeStaffAssignment(school.getId(), teacher, null);
        final ArgumentCaptor<StaffMember> saved = ArgumentCaptor.forClass(StaffMember.class);
        verify(this.staffMemberRepository).save(saved.capture());
        assertEquals(teacher, saved.getValue().getId());
        assertEquals(school, saved.getValue().getSchool());
    }

    @Test
    void assignTeacherMovesAnExistingStaffMember() {
        final School      school  = aSchool("Gloria Fuertes");
        final UUID        teacher = UUID.randomUUID();
        final StaffMember current = StaffMember.builder().id(teacher).school(aSchool("Montessori Norte")).build();
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.personRepository.existsByIdAndTeacherTrue(teacher)).thenReturn(true);
        when(this.staffMemberRepository.findById(teacher)).thenReturn(Optional.of(current));
        assertTrue(this.adapter.assignTeacher(school.getId(), teacher));
        verify(this.policy).authorizeStaffAssignment(school.getId(), teacher, current);
        verify(this.staffMemberRepository).save(current);
        assertEquals(school, current.getSchool());
    }

    @Test
    void unassignTeacherReturnsFalseWhenTheTeacherWorksElsewhere() {
        final UUID teacher = UUID.randomUUID();
        when(this.staffMemberRepository.findById(teacher)).thenReturn(
                Optional.of(StaffMember.builder().id(teacher).school(aSchool("Montessori Norte")).build()));
        assertFalse(this.adapter.unassignTeacher(UUID.randomUUID(), teacher));
        verify(this.staffMemberRepository, never()).delete(any());
    }

    @Test
    void unassignTeacherAuthorizesBeforeRemovingTheStaffMember() {
        final School      school  = aSchool("Gloria Fuertes");
        final UUID        teacher = UUID.randomUUID();
        final StaffMember current = StaffMember.builder().id(teacher).school(school).build();
        when(this.staffMemberRepository.findById(teacher)).thenReturn(Optional.of(current));
        assertTrue(this.adapter.unassignTeacher(school.getId(), teacher));
        verify(this.policy).authorizeStaffRemoval(teacher);
        verify(this.staffMemberRepository).delete(current);
    }

}
