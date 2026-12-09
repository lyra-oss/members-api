package edu.lyra.members.api.adult.rest;

import edu.lyra.members.api.adult.application.AdultView;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RequiredArgsConstructor
class AdultAdapter
        implements RepresentationModelAssembler<AdultView, AdultModel> {

    private final AdultRestMapper mapper;

    private final PagedResourcesAssembler<AdultView> pagedAssembler;

    @Override
    public @NonNull AdultModel toModel(final @NonNull AdultView adult) {
        final AdultModel model = this.mapper.toAdultModel(adult);
        model.add(linkTo(methodOn(AdultController.class).get(adult.id())).withSelfRel());
        return model;
    }

    PagedModel<AdultModel> toPagedModel(final Page<AdultView> page) {
        return this.pagedAssembler.toModel(page, this);
    }

}
