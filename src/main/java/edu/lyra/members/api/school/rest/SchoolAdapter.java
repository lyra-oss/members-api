package edu.lyra.members.api.school.rest;

import edu.lyra.members.api.config.web.ResourceLinks;
import edu.lyra.members.api.school.application.SchoolCommand;
import edu.lyra.members.api.school.application.SchoolView;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RequiredArgsConstructor
class SchoolAdapter
        implements RepresentationModelAssembler<SchoolView, SchoolModel> {

    private final SchoolRestMapper mapper;

    private final PagedResourcesAssembler<SchoolView> pagedAssembler;

    @Override
    public @NonNull SchoolModel toModel(final @NonNull SchoolView school) {
        final SchoolModel model = this.mapper.toModel(school);
        model.add(linkTo(methodOn(SchoolController.class).get(school.id())).withSelfRel());
        if(school.directorId() != null) {
            model.add(ResourceLinks.to("teachers", school.directorId()).withRel("director"));
        }
        return model;
    }

    PagedModel<SchoolModel> toPagedModel(final Page<SchoolView> page) {
        return this.pagedAssembler.toModel(page, this);
    }

    SchoolCommand toCommand(final SchoolRequest request) {
        return this.mapper.toCommand(request);
    }

}
