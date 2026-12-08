package edu.lyra.members.api.person.rest;

import edu.lyra.members.api.person.application.PersonView;
import edu.lyra.members.api.person.application.RegisterPersonCommand;
import edu.lyra.members.api.person.application.UpdatePersonCommand;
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
        implements RepresentationModelAssembler<PersonView, ParentModel> {

    private final PersonRestMapper mapper;
    private final PagedResourcesAssembler<PersonView> pagedAssembler;

    @Override
    public @NonNull ParentModel toModel(final @NonNull PersonView parent) {
        final ParentModel model = this.mapper.toParentModel(parent);
        model.add(linkTo(methodOn(ParentController.class).get(parent.id())).withSelfRel());
        return model;
    }

    PagedModel<ParentModel> toPagedModel(final Page<PersonView> page) {
        return this.pagedAssembler.toModel(page, this);
    }

    RegisterPersonCommand toCommand(final ParentRequest request) {
        return this.mapper.toCommand(request);
    }

    UpdatePersonCommand toCommand(final ParentPatchRequest request) {
        return this.mapper.toCommand(request);
    }

}
