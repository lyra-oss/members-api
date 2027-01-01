package edu.lyra.members.api.adult.application;

import java.util.Collection;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.adult.domain.AdultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@RequiredArgsConstructor
class RepositoryAdultDirectory
        implements AdultDirectory {

    private final AdultRepository       adultRepository;
    private final AdultViewRepository   views;
    private final TeacherMailVisibility mails;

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
        final boolean            mail  = this.mails.showsMail();
        final Page<AdultSummary> found = TeacherMailVisibility.order(mail).page(
                pageable, ordered -> this.views.findTeacherSummaries(adultIds, ordered));
        return mail ? found : found.map(teacher ->
                new AdultSummary(teacher.id(), teacher.name(), teacher.surname(), null));
    }

}
