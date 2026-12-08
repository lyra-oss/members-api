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
class TeacherAdapter
        implements RepresentationModelAssembler<PersonView, TeacherModel> {

    private final PersonRestMapper mapper;
    private final PagedResourcesAssembler<PersonView> pagedAssembler;

    @Override
    public @NonNull TeacherModel toModel(final @NonNull PersonView teacher) {
        final TeacherModel model = this.mapper.toTeacherModel(teacher);
        model.add(linkTo(methodOn(TeacherController.class).get(teacher.id())).withSelfRel());
        return model;
    }

    PagedModel<TeacherModel> toPagedModel(final Page<PersonView> page) {
        return this.pagedAssembler.toModel(page, this);
    }

    RegisterPersonCommand toCommand(final TeacherRequest request) {
        return this.mapper.toCommand(request);
    }

    UpdatePersonCommand toCommand(final TeacherPatchRequest request) {
        return this.mapper.toCommand(request);
    }

}
