package edu.lyra.members.api.person.rest;

import edu.lyra.members.api.person.application.PersonView;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RequiredArgsConstructor
class PersonAdapter
        implements RepresentationModelAssembler<PersonView, PersonModel> {

    private final PersonRestMapper mapper;
    private final PagedResourcesAssembler<PersonView> pagedAssembler;

    @Override
    public @NonNull PersonModel toModel(final @NonNull PersonView person) {
        final PersonModel model = this.mapper.toPersonModel(person);
        model.add(linkTo(methodOn(PersonController.class).get(person.id())).withSelfRel());
        return model;
    }

    PagedModel<PersonModel> toPagedModel(final Page<PersonView> page) {
        return this.pagedAssembler.toModel(page, this);
    }

}
