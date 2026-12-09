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
class TeacherAdapter
        implements RepresentationModelAssembler<AdultView, TeacherModel> {

    private final AdultRestMapper mapper;

    private final PagedResourcesAssembler<AdultView> pagedAssembler;

    @Override
    public @NonNull TeacherModel toModel(final @NonNull AdultView teacher) {
        final TeacherModel model = this.mapper.toTeacherModel(teacher);
        model.add(linkTo(methodOn(TeacherController.class).get(teacher.id())).withSelfRel());
        return model;
    }

    PagedModel<TeacherModel> toPagedModel(final Page<AdultView> page) {
        return this.pagedAssembler.toModel(page, this);
    }

    RegisterAdultCommand toCommand(final TeacherRequest request) {
        return this.mapper.toCommand(request);
    }

    UpdateAdultCommand toCommand(final TeacherPatchRequest request) {
        return this.mapper.toCommand(request);
    }

}
