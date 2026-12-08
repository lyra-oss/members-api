package edu.lyra.members.api.person.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.classroom.domain.Classroom;
import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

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
class TeacherServiceTest {

    private final PersonMapper mapper = Mappers.getMapper(PersonMapper.class);

    @Mock
    private PersonRepository personRepository;
    @Mock
    private SchoolRepository schoolRepository;
    @Mock
    private StaffMemberRepository staffMemberRepository;
    @Mock
    private ClassroomRepository classroomRepository;

    private TeacherPolicy policy;

    private TeacherService service;

    @BeforeEach
    void setUp() {
        this.policy = mock(TeacherPolicy.class);
        //@formatter:off
        this.service = new TeacherService(this.personRepository, this.schoolRepository, this.staffMemberRepository,
                                          this.classroomRepository, this.mapper, this.policy);
        //@formatter:on
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private static Person aTeacher() {
        return Person.builder().id(UUID.randomUUID()).name("Marta").surname("Ibáñez").mail("marta.ibanez@example.com")
                     .teacher(true).build();
    }

    @Test
    void findByIdReturnsEmptyWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findById(id));
    }

    @Test
    void findByIdReturnsTheModelWhenTheTeacherExists() {
        final Person teacher = aTeacher();
        when(this.personRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        assertEquals("Marta", this.service.findById(teacher.getId()).orElseThrow().name());
    }

    @Test
    void findAllReturnsAPageOfTeachers() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.personRepository.findTeachers(pageable)).thenReturn(new PageImpl<>(List.of(aTeacher())));
        assertEquals("Marta", this.service.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void createFlagsTheExistingPersonOfTheSubjectAsATeacher() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        final Person existing = Person.builder().id(subject).name("Already").surname("Registered")
                                      .mail("already.registered@example.com").parent(true).build();
        when(this.personRepository.findById(subject)).thenReturn(Optional.of(existing));
        when(this.personRepository.save(existing)).thenReturn(existing);
        final PersonView model =
                this.service.register(new RegisterPersonCommand("Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Already", model.name());
        assertEquals("Registered", model.surname());
        assertTrue(existing.isTeacher());
        assertTrue(existing.isParent());
    }

    private static void authenticateAs(final UUID id) {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject(id.toString()).build();
        final Authentication authentication = new JwtAuthenticationToken(jwt, List.of());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    void createBuildsANewPersonUnderTheSubjectWhenNonePreviouslyExisted() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        when(this.personRepository.findById(subject)).thenReturn(Optional.empty());
        when(this.personRepository.save(any(Person.class))).thenAnswer(inv -> inv.getArgument(0));
        final PersonView model =
                this.service.register(new RegisterPersonCommand("Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Marta", model.name());
        final ArgumentCaptor<Person> saved = ArgumentCaptor.forClass(Person.class);
        verify(this.personRepository).save(saved.capture());
        assertEquals(subject, saved.getValue().getId());
        assertTrue(saved.getValue().isTeacher());
        assertFalse(saved.getValue().isParent());
    }

    @Test
    void createFailsWhenTheSubjectIsAlreadyATeacher() {
        final Person teacher = aTeacher();
        authenticateAs(teacher.getId());
        when(this.personRepository.findById(teacher.getId())).thenReturn(Optional.of(teacher));
        final RegisterPersonCommand command = new RegisterPersonCommand("Marta", "Ibáñez", "marta.ibanez@example.com");
        assertThrows(DuplicateKeyException.class, () -> this.service.register(command));
        verify(this.personRepository, never()).save(any());
    }

    @Test
    void updateReturnsEmptyWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.update(id, new UpdatePersonCommand(null, "New surname", null)));
    }

    @Test
    void updateAuthorizesBeforeSaving() {
        final Person teacher = aTeacher();
        when(this.personRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        when(this.personRepository.save(teacher)).thenReturn(teacher);
        final PersonView model = this.service
                .update(teacher.getId(), new UpdatePersonCommand(null, "New surname", null)).orElseThrow();
        verify(this.policy).authorizeUpdate(teacher);
        assertEquals("New surname", model.surname());
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final Person teacher = aTeacher();
        when(this.personRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(teacher);
        final UpdatePersonCommand command = new UpdatePersonCommand(null, "New surname", null);
        final UUID                id      = teacher.getId();
        assertThrows(AccessDeniedException.class, () -> this.service.update(id, command));
        verify(this.personRepository, never()).save(any());
    }

    @Test
    void deleteReturnsFalseWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.empty());
        assertFalse(this.service.delete(id));
    }

    @Test
    void deleteAuthorizesAndOnlyRemovesTheTeacherRole() {
        final Person teacher = aTeacher();
        teacher.setParent(true);
        when(this.personRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        assertTrue(this.service.delete(teacher.getId()));
        verify(this.policy).authorizeDelete(teacher);
        verify(this.personRepository).save(teacher);
        verify(this.personRepository, never()).delete(any());
        assertFalse(teacher.isTeacher());
        assertTrue(teacher.isParent());
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final Person teacher = aTeacher();
        when(this.personRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(teacher);
        final UUID id = teacher.getId();
        assertThrows(AccessDeniedException.class, () -> this.service.delete(id));
        verify(this.personRepository, never()).save(any());
        assertTrue(teacher.isTeacher());
    }

    @Test
    void findBySchoolReturnsEmptyWhenTheSchoolDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.schoolRepository.existsById(id)).thenReturn(false);
        assertEquals(Optional.empty(), this.service.findBySchool(id, PageRequest.of(0, 20)));
    }

    @Test
    void findBySchoolReturnsThePagedStaff() {
        final UUID     id       = UUID.randomUUID();
        final Person   teacher  = aTeacher();
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.schoolRepository.existsById(id)).thenReturn(true);
        when(this.staffMemberRepository.findTeacherIdsBySchoolId(id)).thenReturn(Set.of(teacher.getId()));
        when(this.personRepository.findTeachersByIdIn(Set.of(teacher.getId()), pageable))
                .thenReturn(new PageImpl<>(List.of(teacher)));
        assertEquals("Marta", this.service.findBySchool(id, pageable).orElseThrow().getContent().getFirst().name());
    }

    @Test
    void findByClassroomReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findByClassroom(id, PageRequest.of(0, 20)));
    }

    @Test
    void findByClassroomReturnsThePagedTeachingStaff() {
        final UUID      id        = UUID.randomUUID();
        final Person    teacher   = aTeacher();
        final Pageable  pageable  = PageRequest.of(0, 20);
        final Classroom classroom = new Classroom();
        classroom.getTeacherIds().add(teacher.getId());
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        when(this.personRepository.findTeachersByIdIn(Set.of(teacher.getId()), pageable))
                .thenReturn(new PageImpl<>(List.of(teacher)));
        assertEquals("Marta", this.service.findByClassroom(id, pageable).orElseThrow().getContent().getFirst().name());
    }

    @Test
    void findTutorOfReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findTutorOf(id));
    }

    @Test
    void findTutorOfReturnsEmptyWhenNoTutorIsSet() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(new Classroom()));
        assertEquals(Optional.empty(), this.service.findTutorOf(id));
    }

    @Test
    void findTutorOfReturnsTheTutor() {
        final UUID      id        = UUID.randomUUID();
        final Person    tutor     = aTeacher();
        final Classroom classroom = new Classroom();
        classroom.setTutorId(tutor.getId());
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        when(this.personRepository.findByIdAndTeacherTrue(tutor.getId())).thenReturn(Optional.of(tutor));
        assertEquals("Marta", this.service.findTutorOf(id).orElseThrow().name());
    }

}
