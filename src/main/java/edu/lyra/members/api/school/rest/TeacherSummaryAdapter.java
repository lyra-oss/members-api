package edu.lyra.members.api.school.rest;

import edu.lyra.members.api.config.web.ResourceLinks;
import edu.lyra.members.api.person.PersonSummary;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;

@RequiredArgsConstructor
class TeacherSummaryAdapter
        implements RepresentationModelAssembler<PersonSummary, TeacherSummaryModel> {

    private final SchoolRestMapper mapper;
    private final PagedResourcesAssembler<PersonSummary> pagedAssembler;

    @Override
    public @NonNull TeacherSummaryModel toModel(final @NonNull PersonSummary teacher) {
        final TeacherSummaryModel model = this.mapper.toTeacherModel(teacher);
        model.add(ResourceLinks.to("teachers", teacher.id()).withSelfRel());
        return model;
    }

    PagedModel<TeacherSummaryModel> toPagedModel(final Page<PersonSummary> page) {
        return this.pagedAssembler.toModel(page, this);
    }

}
