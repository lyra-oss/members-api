package edu.lyra.members.api.person.application;

import java.util.Collection;
import java.util.UUID;

import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.person.PersonSummary;
import edu.lyra.members.api.person.domain.PersonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@RequiredArgsConstructor
class RepositoryPersonDirectory
        implements PersonDirectory {

    private final PersonRepository personRepository;
    private final PersonMapper     mapper;

    @Override
    public boolean isParent(final UUID personId) {
        return this.personRepository.existsByIdAndParentTrue(personId);
    }

    @Override
    public boolean lockIfParent(final UUID personId) {
        return this.personRepository.findParentForShare(personId).isPresent();
    }

    @Override
    public boolean lockIfTeacher(final UUID personId) {
        return this.personRepository.findTeacherForShare(personId).isPresent();
    }

    @Override
    public Page<PersonSummary> findTeachers(final Collection<UUID> personIds, final Pageable pageable) {
        return this.personRepository.findTeachersByIdIn(personIds, pageable).map(this.mapper::toSummary);
    }

}
