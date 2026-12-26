package edu.lyra.members.api.adult.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultSummary;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepositoryAdultDirectoryTest {

    @Mock
    private AdultRepository adultRepository;

    private RepositoryAdultDirectory directory;

    @BeforeEach
    void setUp() {
        this.directory = new RepositoryAdultDirectory(this.adultRepository, Mappers.getMapper(AdultMapper.class));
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
        final Adult   teacher  = Adult.builder().id(UUID.randomUUID()).name("Marta").surname("Ibáñez")
                                        .mail("marta.ibanez@example.com").teacher(true).build();
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.adultRepository.findByTeacherTrueAndIdIn(Set.of(teacher.getId()), Adult.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(teacher)));
        assertEquals(new AdultSummary(teacher.getId(), "Marta", "Ibáñez", "marta.ibanez@example.com"),
                     this.directory.findTeachers(Set.of(teacher.getId()), pageable).getContent().getFirst());
    }

}
