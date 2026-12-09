package edu.lyra.members.api.kid.rest;

import edu.lyra.members.api.config.web.ResourceLinks;
import edu.lyra.members.api.kid.application.CreateKidCommand;
import edu.lyra.members.api.kid.application.KidView;
import edu.lyra.members.api.kid.application.UpdateKidCommand;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RequiredArgsConstructor
class KidAdapter
        implements RepresentationModelAssembler<KidView, KidModel> {

    private final KidRestMapper mapper;

    private final PagedResourcesAssembler<KidView> pagedAssembler;

    @Override
    public @NonNull KidModel toModel(final @NonNull KidView kid) {
        final KidModel model = this.mapper.toModel(kid);
        model.add(linkTo(methodOn(KidController.class).get(kid.id())).withSelfRel());
        if(kid.parentId() != null) {
            model.add(ResourceLinks.to("parents", kid.parentId()).withRel("parent"));
        }
        if(kid.classroomId() != null) {
            model.add(ResourceLinks.to("classrooms", kid.classroomId()).withRel("classroom"));
        }
        return model;
    }

    PagedModel<KidModel> toPagedModel(final Page<KidView> page) {
        return this.pagedAssembler.toModel(page, this);
    }

    CreateKidCommand toCommand(final KidRequest request) {
        return this.mapper.toCommand(request);
    }

    UpdateKidCommand toCommand(final KidPatchRequest request) {
        return this.mapper.toCommand(request);
    }

}
