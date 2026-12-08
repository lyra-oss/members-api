package edu.lyra.members.api.person.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.person.PersonSummary;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepositoryPersonDirectoryTest {

    @Mock
    private PersonRepository personRepository;

    private RepositoryPersonDirectory directory;

    @BeforeEach
    void setUp() {
        this.directory = new RepositoryPersonDirectory(this.personRepository, Mappers.getMapper(PersonMapper.class));
    }

    @Test
    void answersWhetherSomeoneIsAParent() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.existsByIdAndParentTrue(id)).thenReturn(true).thenReturn(false);
        assertTrue(this.directory.isParent(id));
        assertFalse(this.directory.isParent(id));
    }

    @Test
    void answersFromTheLockedRowWhenSomethingIsAboutToBeLinked() {
        final UUID   id     = UUID.randomUUID();
        final Person person = Person.builder().id(id).build();
        when(this.personRepository.findParentForShare(id)).thenReturn(Optional.of(person)).thenReturn(Optional.empty());
        when(this.personRepository.findTeacherForShare(id)).thenReturn(Optional.of(person))
                                                           .thenReturn(Optional.empty());
        assertTrue(this.directory.lockIfParent(id));
        assertFalse(this.directory.lockIfParent(id));
        assertTrue(this.directory.lockIfTeacher(id));
        assertFalse(this.directory.lockIfTeacher(id));
    }

    @Test
    void summarizesTheTeachersAmongTheGivenPersons() {
        final Person   teacher  = Person.builder().id(UUID.randomUUID()).name("Marta").surname("Ibáñez")
                                        .mail("marta.ibanez@example.com").teacher(true).build();
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.personRepository.findTeachersByIdIn(Set.of(teacher.getId()), pageable))
                .thenReturn(new PageImpl<>(List.of(teacher)));
        assertEquals(new PersonSummary(teacher.getId(), "Marta", "Ibáñez", "marta.ibanez@example.com"),
                     this.directory.findTeachers(Set.of(teacher.getId()), pageable).getContent().getFirst());
    }

}
