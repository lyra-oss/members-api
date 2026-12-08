package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.person.PersonSummary;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import edu.lyra.members.api.school.exceptions.SchoolMismatchException;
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
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassroomServiceTest {

    private final ClassroomMapper mapper = Mappers.getMapper(ClassroomMapper.class);

    @Mock
    private ClassroomRepository classroomRepository;
    @Mock
    private SchoolRepository schoolRepository;
    @Mock
    private PersonDirectory personDirectory;
    @Mock
    private StaffMemberRepository staffMemberRepository;

    private ClassroomPolicy policy;

    private ClassroomService service;

    @BeforeEach
    void setUp() {
        this.policy = mock(ClassroomPolicy.class);
        //@formatter:off
        this.service = new ClassroomService(this.classroomRepository, this.schoolRepository, this.personDirectory,
                                            this.staffMemberRepository, this.mapper, this.policy);
        //@formatter:on
    }

    private UUID aTeacherAt(final School school) {
        final UUID teacherId = UUID.randomUUID();
        lenient().when(this.personDirectory.lockIfTeacher(teacherId)).thenReturn(true);
        lenient().when(this.staffMemberRepository.findForShare(teacherId))
                 .thenReturn(Optional.of(StaffMember.builder().id(teacherId).school(school).build()));
        return teacherId;
    }

    private static Classroom aClassroom(final School school) {
        final Classroom classroom = new Classroom();
        classroom.setCourse(3);
        classroom.setGroup("A");
        classroom.setSchool(school);
        ReflectionTestUtils.setField(classroom, "id", UUID.randomUUID());
        return classroom;
    }

    @Test
    void findByIdReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findById(id));
    }

    @Test
    void findByIdReturnsTheViewWhenTheClassroomExists() {
        final UUID      id        = UUID.randomUUID();
        final Classroom classroom = aClassroom(aSchool());
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        assertEquals(3, this.service.findById(id).orElseThrow().course());
    }

    @Test
    void createFailsWithAnUnresolvableReferenceWhenTheSchoolDoesNotExist() {
        final UUID unknownSchool = UUID.randomUUID();
        when(this.schoolRepository.findById(unknownSchool)).thenReturn(Optional.empty());
        final CreateClassroomCommand command = new CreateClassroomCommand(3, "A", unknownSchool, null);
        assertThrows(UnresolvableReferenceException.class, () -> this.service.create(command));
    }

    @Test
    void createFailsWithAnUnresolvableReferenceWhenTheTutorDoesNotExist() {
        final School school       = aSchool();
        final UUID   unknownTutor = UUID.randomUUID();
        when(this.schoolRepository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.personDirectory.lockIfTeacher(unknownTutor)).thenReturn(false);
        final CreateClassroomCommand command = new CreateClassroomCommand(3, "A", school.getId(), unknownTutor);
        assertThrows(UnresolvableReferenceException.class, () -> this.service.create(command));
    }

    @Test
    void createAuthorizesAgainstTheSchoolBeforeLookingAtTheTutor() {
        final School school = aSchool();
        when(this.schoolRepository.findById(school.getId())).thenReturn(Optional.of(school));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeCreate(school);
        final CreateClassroomCommand command =
                new CreateClassroomCommand(3, "A", school.getId(), UUID.randomUUID());
        assertThrows(AccessDeniedException.class, () -> this.service.create(command));
        verifyNoInteractions(this.personDirectory);
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void createSucceedsWithoutATutor() {
        final School school = aSchool();
        when(this.schoolRepository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.classroomRepository.save(any(Classroom.class))).thenAnswer(inv -> inv.getArgument(0));
        final ClassroomView view = this.service.create(new CreateClassroomCommand(3, "A", school.getId(), null));
        assertEquals(3, view.course());
        assertEquals("A", view.group());
    }

    @Test
    void createFailsWhenTheTutorBelongsToADifferentSchool() {
        final School school = aSchool();
        final UUID   tutor  = aTeacherAt(aSchool());
        when(this.schoolRepository.findById(school.getId())).thenReturn(Optional.of(school));
        final CreateClassroomCommand command = new CreateClassroomCommand(3, "A", school.getId(), tutor);
        assertThrows(SchoolMismatchException.class, () -> this.service.create(command));
        verify(this.classroomRepository, never()).save(any());
    }

    private static School aSchool() {
        final School school = new School();
        school.setName("Gloria Fuertes");
        ReflectionTestUtils.setField(school, "id", UUID.randomUUID());
        return school;
    }

    @Test
    void findAllReturnsAPageOfViews() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.classroomRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(aClassroom(aSchool()))));
        assertEquals("A", this.service.findAll(pageable).getContent().getFirst().group());
    }

    @Test
    void createSavesTheClassroomAtItsSchoolWithItsTutor() {
        final School school = aSchool();
        final UUID   tutor  = aTeacherAt(school);
        when(this.schoolRepository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.classroomRepository.save(any(Classroom.class))).thenAnswer(inv -> inv.getArgument(0));
        final ClassroomView view = this.service.create(new CreateClassroomCommand(3, "A", school.getId(), tutor));
        assertEquals(3, view.course());
        assertEquals(tutor, view.tutorId());
        final ArgumentCaptor<Classroom> saved = ArgumentCaptor.forClass(Classroom.class);
        verify(this.classroomRepository).save(saved.capture());
        assertEquals(school, saved.getValue().getSchool());
    }

    @Test
    void updateReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.update(id, new UpdateClassroomCommand(4, "B")));
    }

    @Test
    void updateAuthorizesBeforeSaving() {
        final UUID      id        = UUID.randomUUID();
        final Classroom classroom = aClassroom(aSchool());
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        when(this.classroomRepository.save(classroom)).thenReturn(classroom);
        final ClassroomView view = this.service.update(id, new UpdateClassroomCommand(4, "B")).orElseThrow();
        verify(this.policy).authorizeUpdate(classroom);
        assertEquals(4, view.course());
        assertEquals("B", view.group());
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final UUID      id        = UUID.randomUUID();
        final Classroom classroom = aClassroom(aSchool());
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(classroom);
        final UpdateClassroomCommand command = new UpdateClassroomCommand(4, "B");
        assertThrows(AccessDeniedException.class, () -> this.service.update(id, command));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void deleteReturnsFalseWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findForUpdate(id)).thenReturn(Optional.empty());
        assertFalse(this.service.delete(id));
    }

    @Test
    void deleteAuthorizesBeforeDeleting() {
        final UUID      id        = UUID.randomUUID();
        final Classroom classroom = aClassroom(aSchool());
        when(this.classroomRepository.findForUpdate(id)).thenReturn(Optional.of(classroom));
        assertTrue(this.service.delete(id));
        verify(this.policy).authorizeDelete(classroom);
        verify(this.classroomRepository).delete(classroom);
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final UUID      id        = UUID.randomUUID();
        final Classroom classroom = aClassroom(aSchool());
        when(this.classroomRepository.findForUpdate(id)).thenReturn(Optional.of(classroom));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(classroom);
        assertThrows(AccessDeniedException.class, () -> this.service.delete(id));
        verify(this.classroomRepository, never()).delete(any());
    }

    @Test
    void addTeacherReturnsFalseWhenTheClassroomDoesNotExist() {
        final UUID classroomId = UUID.randomUUID();
        final UUID teacher     = aTeacherAt(aSchool());
        when(this.classroomRepository.findById(classroomId)).thenReturn(Optional.empty());
        assertFalse(this.service.addTeacher(classroomId, teacher));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void addTeacherReturnsFalseWhenTheTeacherDoesNotExist() {
        final Classroom classroom = aClassroom(aSchool());
        final UUID teacherId = UUID.randomUUID();
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        when(this.personDirectory.lockIfTeacher(teacherId)).thenReturn(false);
        assertFalse(this.service.addTeacher(classroom.getId(), teacherId));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void addTeacherFailsWhenTheTeacherBelongsToADifferentSchool() {
        final School    school    = aSchool();
        final Classroom classroom = aClassroom(school);
        final UUID      teacher   = aTeacherAt(aSchool());
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        final UUID classroomId = classroom.getId();
        assertThrows(SchoolMismatchException.class, () -> this.service.addTeacher(classroomId, teacher));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void addTeacherAuthorizesAddsAndSavesWhenValid() {
        final School    school    = aSchool();
        final Classroom classroom = aClassroom(school);
        final UUID      teacher   = aTeacherAt(school);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        assertTrue(this.service.addTeacher(classroom.getId(), teacher));
        verify(this.policy).authorizeUpdate(classroom);
        assertTrue(classroom.getTeacherIds().contains(teacher));
        verify(this.classroomRepository).save(classroom);
    }

    @Test
    void addTeacherPropagatesAnUnauthorizedRejectionWithoutSaving() {
        final School    school    = aSchool();
        final Classroom classroom = aClassroom(school);
        final UUID      teacher   = aTeacherAt(school);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(classroom);
        final UUID classroomId = classroom.getId();
        assertThrows(AccessDeniedException.class, () -> this.service.addTeacher(classroomId, teacher));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void setTutorReturnsFalseWhenTheClassroomDoesNotExist() {
        final UUID classroomId = UUID.randomUUID();
        final UUID teacher     = aTeacherAt(aSchool());
        when(this.classroomRepository.findById(classroomId)).thenReturn(Optional.empty());
        assertFalse(this.service.setTutor(classroomId, teacher));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void setTutorReturnsFalseWhenTheTeacherDoesNotExist() {
        final Classroom classroom = aClassroom(aSchool());
        final UUID      teacherId = UUID.randomUUID();
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        when(this.personDirectory.lockIfTeacher(teacherId)).thenReturn(false);
        assertFalse(this.service.setTutor(classroom.getId(), teacherId));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void setTutorFailsWhenTheProposedTutorBelongsToADifferentSchool() {
        final School    school    = aSchool();
        final Classroom classroom = aClassroom(school);
        final UUID      teacher   = aTeacherAt(aSchool());
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        final UUID classroomId = classroom.getId();
        assertThrows(SchoolMismatchException.class, () -> this.service.setTutor(classroomId, teacher));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void setTutorAuthorizesSetsAndSavesWhenValid() {
        final School    school    = aSchool();
        final Classroom classroom = aClassroom(school);
        final UUID      teacher   = aTeacherAt(school);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        assertTrue(this.service.setTutor(classroom.getId(), teacher));
        verify(this.policy).authorizeUpdate(classroom);
        assertEquals(teacher, classroom.getTutorId());
        verify(this.classroomRepository).save(classroom);
    }

    @Test
    void setTutorAuthorizesAgainstTheOutgoingTutorBeforeOverwritingIt() {
        final School    school        = aSchool();
        final Classroom classroom     = aClassroom(school);
        final UUID      outgoingTutor = aTeacherAt(school);
        final UUID      proposedTutor = aTeacherAt(school);
        classroom.setTutorId(outgoingTutor);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        final AtomicReference<UUID> tutorSeenDuringAuthorization = new AtomicReference<>();
        doAnswer(invocation -> {
            tutorSeenDuringAuthorization.set(((Classroom) invocation.getArgument(0)).getTutorId());
            return null;
        }).when(this.policy).authorizeUpdate(any());
        this.service.setTutor(classroom.getId(), proposedTutor);
        assertEquals(outgoingTutor, tutorSeenDuringAuthorization.get());
    }

    @Test
    void setTutorPropagatesAnUnauthorizedRejectionWithoutSaving() {
        final School    school    = aSchool();
        final Classroom classroom = aClassroom(school);
        final UUID      teacher   = aTeacherAt(school);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(classroom);
        final UUID classroomId = classroom.getId();
        assertThrows(AccessDeniedException.class, () -> this.service.setTutor(classroomId, teacher));
        verify(this.classroomRepository, never()).save(any());
        assertNull(classroom.getTutorId());
    }

    @Test
    void findBySchoolReturnsEmptyWhenTheSchoolDoesNotExist() {
        final UUID schoolId = UUID.randomUUID();
        when(this.schoolRepository.existsById(schoolId)).thenReturn(false);
        assertEquals(Optional.empty(), this.service.findBySchool(schoolId, PageRequest.of(0, 20)));
    }

    @Test
    void findBySchoolReturnsThePagedClassrooms() {
        final School   school   = aSchool();
        final UUID     schoolId = school.getId();
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.schoolRepository.existsById(schoolId)).thenReturn(true);
        when(this.classroomRepository.findBySchoolIdOrderByCourseAscGroupAsc(schoolId, pageable))
                .thenReturn(new PageImpl<>(List.of(aClassroom(school))));
        assertEquals(3, this.service.findBySchool(schoolId, pageable).orElseThrow().getContent().getFirst().course());
    }

    @Test
    void findTeachersReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findTeachers(id, PageRequest.of(0, 20)));
    }

    @Test
    void findTeachersAsksForTheClassroomsTeachingStaff() {
        final Classroom               classroom = aClassroom(aSchool());
        final UUID                    teacherId = UUID.randomUUID();
        final Pageable                pageable  = PageRequest.of(0, 20);
        final PageImpl<PersonSummary> page      = new PageImpl<>(List.of());
        classroom.getTeacherIds().add(teacherId);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        when(this.personDirectory.findTeachers(Set.of(teacherId), pageable)).thenReturn(page);
        assertEquals(Optional.of(page), this.service.findTeachers(classroom.getId(), pageable));
    }

    @Test
    void removeTeacherReturnsFalseWhenTheyAreNotOnTheTeachingStaff() {
        final Classroom classroom = aClassroom(aSchool());
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        assertFalse(this.service.removeTeacher(classroom.getId(), UUID.randomUUID()));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void removeTeacherAuthorizesBeforeRemovingAndKeepsTheTutor() {
        final Classroom classroom = aClassroom(aSchool());
        final UUID      teacherId = UUID.randomUUID();
        classroom.setTutorId(teacherId);
        classroom.getTeacherIds().add(teacherId);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        assertTrue(this.service.removeTeacher(classroom.getId(), teacherId));
        verify(this.policy).authorizeUpdate(classroom);
        verify(this.classroomRepository).save(classroom);
        assertFalse(classroom.getTeacherIds().contains(teacherId));
        assertEquals(teacherId, classroom.getTutorId());
    }

    @Test
    void removeTutorReturnsFalseWhenThereIsNone() {
        final Classroom classroom = aClassroom(aSchool());
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        assertFalse(this.service.removeTutor(classroom.getId()));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void removeTutorAuthorizesAgainstTheOutgoingTutorBeforeClearingIt() {
        final Classroom classroom = aClassroom(aSchool());
        final UUID      tutorId   = UUID.randomUUID();
        classroom.setTutorId(tutorId);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        final AtomicReference<UUID> tutorSeenDuringAuthorization = new AtomicReference<>();
        doAnswer(invocation -> {
            tutorSeenDuringAuthorization.set(((Classroom) invocation.getArgument(0)).getTutorId());
            return null;
        }).when(this.policy).authorizeUpdate(classroom);
        assertTrue(this.service.removeTutor(classroom.getId()));
        assertEquals(tutorId, tutorSeenDuringAuthorization.get());
        assertNull(classroom.getTutorId());
        verify(this.classroomRepository).save(classroom);
    }

}
