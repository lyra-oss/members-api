package edu.lyra.members.api.school.rest;

import edu.lyra.members.api.config.web.ResourceLinks;
import edu.lyra.members.api.school.application.ClassroomView;
import edu.lyra.members.api.school.application.CreateClassroomCommand;
import edu.lyra.members.api.school.application.UpdateClassroomCommand;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RequiredArgsConstructor
class ClassroomAdapter
        implements RepresentationModelAssembler<ClassroomView, ClassroomModel> {

    private final ClassroomRestMapper mapper;

    private final PagedResourcesAssembler<ClassroomView> pagedAssembler;

    @Override
    public @NonNull ClassroomModel toModel(final @NonNull ClassroomView classroom) {
        final ClassroomModel model = this.mapper.toModel(classroom);
        model.add(linkTo(methodOn(ClassroomController.class).get(classroom.id())).withSelfRel());
        if(classroom.tutorId() != null) {
            model.add(ResourceLinks.to("teachers", classroom.tutorId()).withRel("tutor"));
        }
        return model;
    }

    PagedModel<ClassroomModel> toPagedModel(final Page<ClassroomView> page) {
        return this.pagedAssembler.toModel(page, this);
    }

    CreateClassroomCommand toCommand(final ClassroomRequest request) {
        return this.mapper.toCommand(request);
    }

    UpdateClassroomCommand toCommand(final ClassroomPatchRequest request) {
        return this.mapper.toCommand(request);
    }

}
