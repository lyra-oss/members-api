package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.person.PersonSummary;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import edu.lyra.members.api.school.exceptions.DirectorNotOnStaffException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SchoolServiceTest {

    private final SchoolMapper        mapper = Mappers.getMapper(SchoolMapper.class);
    @Mock
    private       SchoolRepository    repository;
    @Mock
    private       StaffMemberRepository staffMemberRepository;
    @Mock
    private       PersonDirectory     personDirectory;
    @Mock
    private       ClassroomRepository classroomRepository;
    private       SchoolPolicy        policy;

    private SchoolService service;

    @BeforeEach
    void setUp() {
        this.policy  = mock(SchoolPolicy.class);
        this.service = new SchoolService(this.repository, this.staffMemberRepository, this.personDirectory,
                                         this.classroomRepository, this.mapper, this.policy);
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
        assertEquals(Optional.empty(), this.service.findById(id));
    }

    @Test
    void findByIdReturnsTheViewWhenTheSchoolExists() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        assertEquals("Gloria Fuertes", this.service.findById(id).orElseThrow().name());
    }

    @Test
    void findAllReturnsAPageOfViews() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.repository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(aSchool("Gloria Fuertes"))));
        assertEquals("Gloria Fuertes", this.service.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void createMapsAndSavesTheCommand() {
        final School saved = aSchool("Gloria Fuertes");
        when(this.repository.save(any(School.class))).thenReturn(saved);
        final SchoolView view = this.service.create(new SchoolCommand("Gloria Fuertes"));
        assertEquals("Gloria Fuertes", view.name());
        verify(this.policy).authorizeCreate();
    }

    @Test
    void createSavesNothingWhenThePolicyRefuses() {
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeCreate();
        final SchoolCommand command = new SchoolCommand("Gloria Fuertes");
        assertThrows(AccessDeniedException.class, () -> this.service.create(command));
        verify(this.repository, never()).save(any());
    }

    @Test
    void updateReturnsEmptyWhenTheSchoolDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.repository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.update(id, new SchoolCommand("New name")));
    }

    @Test
    void updateAuthorizesBeforeSaving() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Old name");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        when(this.repository.save(school)).thenReturn(school);
        final SchoolView view = this.service.update(id, new SchoolCommand("New name")).orElseThrow();
        verify(this.policy).authorizeUpdate(school);
        assertEquals("New name", view.name());
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Old name");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(school);
        final SchoolCommand command = new SchoolCommand("New name");
        assertThrows(AccessDeniedException.class, () -> this.service.update(id, command));
        verify(this.repository, never()).save(any());
    }

    @Test
    void deleteReturnsFalseWhenTheSchoolDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.repository.findById(id)).thenReturn(Optional.empty());
        assertFalse(this.service.delete(id));
    }

    @Test
    void deleteAuthorizesBeforeDeleting() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        assertTrue(this.service.delete(id));
        verify(this.policy).authorizeDelete(school);
        verify(this.repository).delete(school);
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(school);
        assertThrows(AccessDeniedException.class, () -> this.service.delete(id));
        verify(this.repository, never()).delete(any());
    }

    @Test
    void findByTeacherReturnsEmptyWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.staffMemberRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findByTeacher(id));
    }

    @Test
    void findByTeacherReturnsTheTeachersSchool() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.staffMemberRepository.findById(id))
                .thenReturn(Optional.of(StaffMember.builder().id(id).school(school).build()));
        assertEquals("Gloria Fuertes", this.service.findByTeacher(id).orElseThrow().name());
    }

    @Test
    void findByClassroomReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findByClassroom(id));
    }

    @Test
    void findByClassroomReturnsTheClassroomsSchool() {
        final UUID      id        = UUID.randomUUID();
        final School    school    = aSchool("Gloria Fuertes");
        final Classroom classroom = new Classroom();
        classroom.setSchool(school);
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        assertEquals("Gloria Fuertes", this.service.findByClassroom(id).orElseThrow().name());
    }

    @Test
    void assignTeacherReturnsFalseWhenTheSchoolDoesNotExist() {
        final UUID schoolId = UUID.randomUUID();
        when(this.repository.findById(schoolId)).thenReturn(Optional.empty());
        assertFalse(this.service.assignTeacher(schoolId, UUID.randomUUID()));
        verify(this.staffMemberRepository, never()).save(any());
    }

    @Test
    void assignTeacherReturnsFalseWhenThePersonIsNotATeacher() {
        final School school = aSchool("Gloria Fuertes");
        final UUID   person = UUID.randomUUID();
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.personDirectory.lockIfTeacher(person)).thenReturn(false);
        assertFalse(this.service.assignTeacher(school.getId(), person));
        verify(this.staffMemberRepository, never()).save(any());
    }

    @Test
    void assignTeacherAddsTheTeacherToTheStaff() {
        final School school  = aSchool("Gloria Fuertes");
        final UUID   teacher = UUID.randomUUID();
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.personDirectory.lockIfTeacher(teacher)).thenReturn(true);
        when(this.staffMemberRepository.findForUpdate(teacher)).thenReturn(Optional.empty());
        assertTrue(this.service.assignTeacher(school.getId(), teacher));
        verify(this.policy).authorizeStaffAssignment(school, teacher, null);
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
        when(this.personDirectory.lockIfTeacher(teacher)).thenReturn(true);
        when(this.staffMemberRepository.findForUpdate(teacher)).thenReturn(Optional.of(current));
        assertTrue(this.service.assignTeacher(school.getId(), teacher));
        verify(this.policy).authorizeStaffAssignment(school, teacher, current);
        verify(this.staffMemberRepository).save(current);
        assertEquals(school, current.getSchool());
    }

    @Test
    void unassignTeacherReturnsFalseWhenTheTeacherWorksElsewhere() {
        final UUID teacher = UUID.randomUUID();
        when(this.staffMemberRepository.findForUpdate(teacher)).thenReturn(
                Optional.of(StaffMember.builder().id(teacher).school(aSchool("Montessori Norte")).build()));
        assertFalse(this.service.unassignTeacher(UUID.randomUUID(), teacher));
        verify(this.staffMemberRepository, never()).delete(any());
    }

    @Test
    void unassignTeacherAuthorizesBeforeRemovingTheStaffMember() {
        final School      school  = aSchool("Gloria Fuertes");
        final UUID        teacher = UUID.randomUUID();
        final StaffMember current = StaffMember.builder().id(teacher).school(school).build();
        when(this.staffMemberRepository.findForUpdate(teacher)).thenReturn(Optional.of(current));
        assertTrue(this.service.unassignTeacher(school.getId(), teacher));
        verify(this.policy).authorizeStaffRemoval(current);
        verify(this.staffMemberRepository).delete(current);
    }

    @Test
    void findTeachersReturnsEmptyWhenTheSchoolDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.repository.existsById(id)).thenReturn(false);
        assertEquals(Optional.empty(), this.service.findTeachers(id, PageRequest.of(0, 20)));
    }

    @Test
    void findTeachersAsksForTheSchoolsStaff() {
        final UUID                    id       = UUID.randomUUID();
        final UUID                    teacher  = UUID.randomUUID();
        final Pageable                pageable = PageRequest.of(0, 20);
        final PageImpl<PersonSummary> page     = new PageImpl<>(List.of());
        when(this.repository.existsById(id)).thenReturn(true);
        when(this.staffMemberRepository.findTeacherIdsBySchoolId(id)).thenReturn(Set.of(teacher));
        when(this.personDirectory.findTeachers(Set.of(teacher), pageable)).thenReturn(page);
        assertEquals(Optional.of(page), this.service.findTeachers(id, pageable));
    }

    @Test
    void appointDirectorReturnsFalseWhenTheSchoolOrTheTeacherIsMissing() {
        final School school = aSchool("Gloria Fuertes");
        final UUID   person = UUID.randomUUID();
        when(this.repository.findById(school.getId())).thenReturn(Optional.empty()).thenReturn(Optional.of(school));
        assertFalse(this.service.appointDirector(school.getId(), person));
        assertFalse(this.service.appointDirector(school.getId(), person));
        verify(this.repository, never()).save(any());
    }

    @Test
    void appointDirectorRefusesSomeoneWhoDoesNotWorkThere() {
        final School school  = aSchool("Gloria Fuertes");
        final UUID   teacher = UUID.randomUUID();
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.personDirectory.lockIfTeacher(teacher)).thenReturn(true);
        when(this.staffMemberRepository.findForShare(teacher)).thenReturn(
                Optional.of(StaffMember.builder().id(teacher).school(aSchool("Montessori Norte")).build()));
        final UUID schoolId = school.getId();
        assertThrows(DirectorNotOnStaffException.class, () -> this.service.appointDirector(schoolId, teacher));
        verify(this.repository, never()).save(any());
    }

    @Test
    void appointDirectorAuthorizesAndRecordsTheDirector() {
        final School school  = aSchool("Gloria Fuertes");
        final UUID   teacher = UUID.randomUUID();
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.personDirectory.lockIfTeacher(teacher)).thenReturn(true);
        when(this.staffMemberRepository.findForShare(teacher))
                .thenReturn(Optional.of(StaffMember.builder().id(teacher).school(school).build()));
        assertTrue(this.service.appointDirector(school.getId(), teacher));
        verify(this.policy).authorizeDirectorChange(school);
        verify(this.repository).save(school);
        assertEquals(teacher, school.getDirectorId());
    }

    @Test
    void removeDirectorReturnsFalseWhenThereIsNone() {
        final School school = aSchool("Gloria Fuertes");
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        assertFalse(this.service.removeDirector(school.getId()));
        verify(this.repository, never()).save(any());
    }

    @Test
    void removeDirectorAuthorizesAndClearsTheDirector() {
        final School school = aSchool("Gloria Fuertes");
        school.setDirectorId(UUID.randomUUID());
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        assertTrue(this.service.removeDirector(school.getId()));
        verify(this.policy).authorizeDirectorChange(school);
        verify(this.repository).save(school);
        assertNull(school.getDirectorId());
    }

}
