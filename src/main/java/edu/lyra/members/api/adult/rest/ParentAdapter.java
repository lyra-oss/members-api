package edu.lyra.members.api.adult.rest;

import edu.lyra.members.api.adult.application.AdultView;
import edu.lyra.members.api.adult.application.RegisterAdultCommand;
import edu.lyra.members.api.adult.application.UpdateAdultCommand;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RequiredArgsConstructor
class ParentAdapter
        implements RepresentationModelAssembler<AdultView, ParentModel> {

    private final AdultRestMapper mapper;

    private final PagedResourcesAssembler<AdultView> pagedAssembler;

    @Override
    public @NonNull ParentModel toModel(final @NonNull AdultView parent) {
        final ParentModel model = this.mapper.toParentModel(parent);
        model.add(linkTo(methodOn(ParentController.class).get(parent.id())).withSelfRel());
        return model;
    }

    PagedModel<ParentModel> toPagedModel(final Page<AdultView> page) {
        return this.pagedAssembler.toModel(page, this);
    }

    RegisterAdultCommand toCommand(final ParentRequest request) {
        return this.mapper.toCommand(request);
    }

    UpdateAdultCommand toCommand(final ParentPatchRequest request) {
        return this.mapper.toCommand(request);
    }

}
