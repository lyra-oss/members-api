package edu.lyra.members.api.school.rest;

import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.config.web.ResourceLinks;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;

@RequiredArgsConstructor
class TeacherSummaryAdapter
        implements RepresentationModelAssembler<AdultSummary, TeacherSummaryModel> {

    private final SchoolRestMapper mapper;

    private final PagedResourcesAssembler<AdultSummary> pagedAssembler;

    @Override
    public @NonNull TeacherSummaryModel toModel(final @NonNull AdultSummary teacher) {
        final TeacherSummaryModel model = this.mapper.toTeacherModel(teacher);
        model.add(ResourceLinks.to("teachers", teacher.id()).withSelfRel());
        return model;
    }

    PagedModel<TeacherSummaryModel> toPagedModel(final Page<AdultSummary> page) {
        return this.pagedAssembler.toModel(page, this);
    }

}
