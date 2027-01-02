package edu.lyra.members.api.adult.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepositoryAdultDirectoryTest {

    @Mock
    private AdultRepository adultRepository;
    @Mock
    private AdultViewRepository views;

    private RepositoryAdultDirectory directory;

    @BeforeEach
    void setUp() {
        this.directory = new RepositoryAdultDirectory(this.adultRepository, this.views,
                                                      new TeacherMailVisibility(this.views));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void answersWhetherSomeoneIsAParent() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.existsByIdAndParentTrue(id)).thenReturn(true).thenReturn(false);
        assertTrue(this.directory.isParent(id));
        assertFalse(this.directory.isParent(id));
    }

    @Test
    void answersFromTheLockedRowWhenSomethingIsAboutToBeLinked() {
        final UUID   id     = UUID.randomUUID();
        final Adult adult = Adult.builder().id(id).build();
        when(this.adultRepository.findParentForShare(id)).thenReturn(Optional.of(adult)).thenReturn(Optional.empty());
        when(this.adultRepository.findTeacherForShare(id)).thenReturn(Optional.of(adult))
                                                           .thenReturn(Optional.empty());
        assertTrue(this.directory.lockIfParent(id));
        assertFalse(this.directory.lockIfParent(id));
        assertTrue(this.directory.lockIfTeacher(id));
        assertFalse(this.directory.lockIfTeacher(id));
    }

    @Test
    void summarizesTheTeachersAmongTheGivenAdults() {
        authenticateAs(UUID.randomUUID(), "admin");
        final AdultSummary teacher = aSummary();
        assertEquals(teacher, this.listed(teacher));
    }

    @Test
    void summarizesNoMailForACallerWhoIsNoTeacher() {
        authenticateAs(UUID.randomUUID());
        final AdultSummary teacher = aSummary();
        assertEquals(new AdultSummary(teacher.id(), "Marta", "Ibáñez", null), this.listed(teacher));
    }

    private static AdultSummary aSummary() {
        return new AdultSummary(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
    }

    private AdultSummary listed(final AdultSummary teacher) {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.views.findTeacherSummaries(Set.of(teacher.id()), Adult.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(teacher)));
        return this.directory.findTeachers(Set.of(teacher.id()), pageable).getContent().getFirst();
    }

}
