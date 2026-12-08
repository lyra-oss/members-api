package edu.lyra.members.api.person.rest;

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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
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
class TeacherAdapterTest {

    private final TeacherMapper mapper = Mappers.getMapper(TeacherMapper.class);

    @Mock
    private PersonRepository personRepository;
    @Mock
    private SchoolRepository schoolRepository;
    @Mock
    private StaffMemberRepository staffMemberRepository;
    @Mock
    private ClassroomRepository classroomRepository;
    @Mock
    private PagedResourcesAssembler<Person> pagedAssembler;

    private TeacherPolicy policy;

    private TeacherAdapter adapter;

    @BeforeEach
    void setUp() {
        this.policy = mock(TeacherPolicy.class);
        //@formatter:off
        this.adapter = new TeacherAdapter(this.personRepository, this.schoolRepository, this.staffMemberRepository,
                                          this.classroomRepository, this.mapper, this.policy);
        //@formatter:on
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
    }

    @Test
    void toModelAddsASelfLink() {
        final Person       teacher = aTeacher("Marta");
        final TeacherModel model   = this.adapter.toModel(teacher);
        assertEquals("Marta", model.getName());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/teachers/" + teacher.getId()));
    }

    private static Person aTeacher(final String name) {
        return Person.builder().id(UUID.randomUUID()).name(name).surname("Ibáñez").mail("marta.ibanez@example.com")
                     .teacher(true).build();
    }

    @Test
    void findByIdReturnsEmptyWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.adapter.findById(id));
    }

    @Test
    void findByIdReturnsTheModelWhenTheTeacherExists() {
        final Person teacher = aTeacher("Marta");
        when(this.personRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        assertEquals("Marta", this.adapter.findById(teacher.getId()).orElseThrow().getName());
    }

    @Test
    void findAllDelegatesToThePagedResourcesAssembler() {
        final Pageable     pageable = PageRequest.of(0, 20);
        final Page<Person> page     = new PageImpl<>(List.of(aTeacher("Marta")));
        when(this.personRepository.findTeachers(pageable)).thenReturn(page);
        final PagedModel<TeacherModel> expected = PagedModel.empty();
        when(this.pagedAssembler.toModel(page, this.adapter)).thenReturn(expected);
        assertEquals(expected, this.adapter.findAll(pageable, this.pagedAssembler));
    }

    @Test
    void createFlagsTheExistingPersonOfTheSubjectAsATeacher() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        final Person existing = Person.builder().id(subject).name("Already").surname("Registered")
                                      .mail("already.registered@example.com").parent(true).build();
        when(this.personRepository.findById(subject)).thenReturn(Optional.of(existing));
        when(this.personRepository.save(existing)).thenReturn(existing);
        final TeacherModel model =
                this.adapter.create(new TeacherRequest("Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Already", model.getName());
        assertEquals("Registered", model.getSurname());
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
        final TeacherModel model =
                this.adapter.create(new TeacherRequest("Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Marta", model.getName());
        final ArgumentCaptor<Person> saved = ArgumentCaptor.forClass(Person.class);
        verify(this.personRepository).save(saved.capture());
        assertEquals(subject, saved.getValue().getId());
        assertTrue(saved.getValue().isTeacher());
        assertFalse(saved.getValue().isParent());
    }

    @Test
    void createFailsWhenTheSubjectIsAlreadyATeacher() {
        final Person teacher = aTeacher("Marta");
        authenticateAs(teacher.getId());
        when(this.personRepository.findById(teacher.getId())).thenReturn(Optional.of(teacher));
        final TeacherRequest request = new TeacherRequest("Marta", "Ibáñez", "marta.ibanez@example.com");
        assertThrows(DuplicateKeyException.class, () -> this.adapter.create(request));
        verify(this.personRepository, never()).save(any());
    }

    @Test
    void updateReturnsEmptyWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.adapter.update(id, new TeacherPatchRequest(null, "New surname", null)));
    }

    @Test
    void updateAuthorizesBeforeSaving() {
        final Person teacher = aTeacher("Marta");
        when(this.personRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        when(this.personRepository.save(teacher)).thenReturn(teacher);
        final TeacherModel model = this.adapter
                .update(teacher.getId(), new TeacherPatchRequest(null, "New surname", null)).orElseThrow();
        verify(this.policy).authorizeUpdate(teacher);
        assertEquals("New surname", model.getSurname());
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final Person teacher = aTeacher("Marta");
        when(this.personRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(teacher);
        final TeacherPatchRequest request = new TeacherPatchRequest(null, "New surname", null);
        final UUID                id      = teacher.getId();
        assertThrows(AccessDeniedException.class, () -> this.adapter.update(id, request));
        verify(this.personRepository, never()).save(any());
    }

    @Test
    void deleteReturnsFalseWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.empty());
        assertFalse(this.adapter.delete(id));
    }

    @Test
    void deleteAuthorizesAndOnlyRemovesTheTeacherRole() {
        final Person teacher = aTeacher("Marta");
        teacher.setParent(true);
        when(this.personRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        assertTrue(this.adapter.delete(teacher.getId()));
        verify(this.policy).authorizeDelete(teacher);
        verify(this.personRepository).save(teacher);
        verify(this.personRepository, never()).delete(any());
        assertFalse(teacher.isTeacher());
        assertTrue(teacher.isParent());
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final Person teacher = aTeacher("Marta");
        when(this.personRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(teacher);
        final UUID id = teacher.getId();
        assertThrows(AccessDeniedException.class, () -> this.adapter.delete(id));
        verify(this.personRepository, never()).save(any());
        assertTrue(teacher.isTeacher());
    }

    @Test
    void findBySchoolReturnsEmptyWhenTheSchoolDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.schoolRepository.existsById(id)).thenReturn(false);
        assertEquals(Optional.empty(),
                     this.adapter.findBySchool(id, PageRequest.of(0, 20), this.pagedAssembler));
    }

    @Test
    void findBySchoolReturnsThePagedStaff() {
        final UUID     id       = UUID.randomUUID();
        final Person   teacher  = aTeacher("Marta");
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.schoolRepository.existsById(id)).thenReturn(true);
        when(this.staffMemberRepository.findTeacherIdsBySchoolId(id)).thenReturn(Set.of(teacher.getId()));
        final Page<Person> page = new PageImpl<>(List.of(teacher));
        when(this.personRepository.findTeachersByIdIn(Set.of(teacher.getId()), pageable)).thenReturn(page);
        final PagedModel<TeacherModel> expected = PagedModel.empty();
        when(this.pagedAssembler.toModel(page, this.adapter)).thenReturn(expected);
        assertEquals(expected, this.adapter.findBySchool(id, pageable, this.pagedAssembler).orElseThrow());
    }

    @Test
    void findByClassroomReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(),
                     this.adapter.findByClassroom(id, PageRequest.of(0, 20), this.pagedAssembler));
    }

    @Test
    void findByClassroomReturnsThePagedTeachingStaff() {
        final UUID      id        = UUID.randomUUID();
        final Person    teacher   = aTeacher("Marta");
        final Pageable  pageable  = PageRequest.of(0, 20);
        final Classroom classroom = new Classroom();
        classroom.getTeacherIds().add(teacher.getId());
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        final Page<Person> page = new PageImpl<>(List.of(teacher));
        when(this.personRepository.findTeachersByIdIn(Set.of(teacher.getId()), pageable)).thenReturn(page);
        final PagedModel<TeacherModel> expected = PagedModel.empty();
        when(this.pagedAssembler.toModel(page, this.adapter)).thenReturn(expected);
        assertEquals(expected, this.adapter.findByClassroom(id, pageable, this.pagedAssembler).orElseThrow());
    }

    @Test
    void findTutorOfReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.adapter.findTutorOf(id));
    }

    @Test
    void findTutorOfReturnsEmptyWhenNoTutorIsSet() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(new Classroom()));
        assertEquals(Optional.empty(), this.adapter.findTutorOf(id));
    }

    @Test
    void findTutorOfReturnsTheTutor() {
        final UUID      id        = UUID.randomUUID();
        final Person    tutor     = aTeacher("Marta");
        final Classroom classroom = new Classroom();
        classroom.setTutorId(tutor.getId());
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        when(this.personRepository.findByIdAndTeacherTrue(tutor.getId())).thenReturn(Optional.of(tutor));
        assertEquals("Marta", this.adapter.findTutorOf(id).orElseThrow().getName());
    }

}
