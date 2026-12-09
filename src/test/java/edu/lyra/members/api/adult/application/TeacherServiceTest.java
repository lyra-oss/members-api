package edu.lyra.members.api.adult.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.adult.exceptions.AlreadyRegisteredException;
import org.junit.jupiter.api.AfterEach;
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
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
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

    private final AdultMapper mapper = Mappers.getMapper(AdultMapper.class);

    @Mock
    private AdultRepository adultRepository;

    private TeacherPolicy policy;

    private TeacherService service;

    @BeforeEach
    void setUp() {
        this.policy = mock(TeacherPolicy.class);
        this.service = new TeacherService(this.adultRepository, this.mapper, this.policy);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private static Adult aTeacher() {
        return Adult.builder().id(UUID.randomUUID()).name("Marta").surname("Ibáñez").mail("marta.ibanez@example.com")
                     .teacher(true).build();
    }

    @Test
    void findByIdReturnsEmptyWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findById(id));
    }

    @Test
    void findByIdReturnsTheViewWhenTheTeacherExists() {
        final Adult teacher = aTeacher();
        when(this.adultRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        assertEquals("Marta", this.service.findById(teacher.getId()).orElseThrow().name());
    }

    @Test
    void findAllReturnsAPageOfTeachers() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.adultRepository.findTeachers(pageable)).thenReturn(new PageImpl<>(List.of(aTeacher())));
        assertEquals("Marta", this.service.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void registerFlagsTheExistingAdultOfTheSubjectAsATeacher() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        final Adult existing = Adult.builder().id(subject).name("Already").surname("Registered")
                                      .mail("already.registered@example.com").parent(true).build();
        when(this.adultRepository.findById(subject)).thenReturn(Optional.of(existing));
        when(this.adultRepository.save(existing)).thenReturn(existing);
        final AdultView view =
                this.service.register(new RegisterAdultCommand("Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Already", view.name());
        assertEquals("Registered", view.surname());
        assertTrue(existing.isTeacher());
        assertTrue(existing.isParent());
    }

    @Test
    void registerBuildsANewAdultUnderTheSubjectWhenNonePreviouslyExisted() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        when(this.adultRepository.findById(subject)).thenReturn(Optional.empty());
        when(this.adultRepository.save(any(Adult.class))).thenAnswer(inv -> inv.getArgument(0));
        final AdultView view =
                this.service.register(new RegisterAdultCommand("Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Marta", view.name());
        final ArgumentCaptor<Adult> saved = ArgumentCaptor.forClass(Adult.class);
        verify(this.adultRepository).save(saved.capture());
        assertEquals(subject, saved.getValue().getId());
        assertTrue(saved.getValue().isTeacher());
        assertFalse(saved.getValue().isParent());
    }

    @Test
    void registerFailsWhenTheSubjectIsAlreadyATeacher() {
        final Adult teacher = aTeacher();
        authenticateAs(teacher.getId());
        when(this.adultRepository.findById(teacher.getId())).thenReturn(Optional.of(teacher));
        final RegisterAdultCommand command = new RegisterAdultCommand("Marta", "Ibáñez", "marta.ibanez@example.com");
        assertThrows(AlreadyRegisteredException.class, () -> this.service.register(command));
        verify(this.adultRepository, never()).save(any());
    }

    @Test
    void updateReturnsEmptyWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findByIdAndTeacherTrue(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.update(id, new UpdateAdultCommand(null, "New surname", null)));
    }

    @Test
    void updateAuthorizesBeforeSaving() {
        final Adult teacher = aTeacher();
        when(this.adultRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        when(this.adultRepository.save(teacher)).thenReturn(teacher);
        final AdultView view = this.service
                .update(teacher.getId(), new UpdateAdultCommand(null, "New surname", null)).orElseThrow();
        verify(this.policy).authorizeUpdate(teacher);
        assertEquals("New surname", view.surname());
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final Adult teacher = aTeacher();
        when(this.adultRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(teacher);
        final UpdateAdultCommand command = new UpdateAdultCommand(null, "New surname", null);
        final UUID                id      = teacher.getId();
        assertThrows(AccessDeniedException.class, () -> this.service.update(id, command));
        verify(this.adultRepository, never()).save(any());
    }

    @Test
    void deleteReturnsFalseWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findTeacherForUpdate(id)).thenReturn(Optional.empty());
        assertFalse(this.service.delete(id));
    }

    @Test
    void deleteAuthorizesAndOnlyRemovesTheTeacherRole() {
        final Adult teacher = aTeacher();
        teacher.setParent(true);
        when(this.adultRepository.findTeacherForUpdate(teacher.getId())).thenReturn(Optional.of(teacher));
        assertTrue(this.service.delete(teacher.getId()));
        verify(this.policy).authorizeDelete(teacher);
        verify(this.adultRepository).save(teacher);
        verify(this.adultRepository, never()).delete(any());
        assertFalse(teacher.isTeacher());
        assertTrue(teacher.isParent());
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final Adult teacher = aTeacher();
        when(this.adultRepository.findTeacherForUpdate(teacher.getId())).thenReturn(Optional.of(teacher));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(teacher);
        final UUID id = teacher.getId();
        assertThrows(AccessDeniedException.class, () -> this.service.delete(id));
        verify(this.adultRepository, never()).save(any());
        assertTrue(teacher.isTeacher());
    }

}
