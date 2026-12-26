package edu.lyra.members.api.adult.application;

import java.util.Collection;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@RequiredArgsConstructor
class RepositoryAdultDirectory
        implements AdultDirectory {

    private final AdultRepository adultRepository;
    private final AdultMapper     mapper;

    @Override
    public boolean isParent(final UUID adultId) {
        return this.adultRepository.existsByIdAndParentTrue(adultId);
    }

    @Override
    public boolean lockIfParent(final UUID adultId) {
        return this.adultRepository.findParentForShare(adultId).isPresent();
    }

    @Override
    public boolean lockIfTeacher(final UUID adultId) {
        return this.adultRepository.findTeacherForShare(adultId).isPresent();
    }

    @Override
    public Page<AdultSummary> findTeachers(final Collection<UUID> adultIds, final Pageable pageable) {
        return this.adultRepository.findByTeacherTrueAndIdIn(adultIds, Adult.ORDER.of(pageable))
                                   .map(this.mapper::toSummary);
    }

}
