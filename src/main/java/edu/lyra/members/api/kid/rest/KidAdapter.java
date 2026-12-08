package edu.lyra.members.api.kid.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.classroom.domain.Classroom;
import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Slf4j
@RequiredArgsConstructor
class KidAdapter
        implements RepresentationModelAssembler<Kid, KidModel> {

    private final KidRepository                 kidRepository;
    private final PersonRepository              personRepository;
    private final ClassroomRepository           classroomRepository;
    private final KidVisibilityStrategyResolver visibilityResolver;
    private final KidMapper                     mapper;
    private final KidPolicy                     policy;

    Optional<KidModel> findById(final UUID id) {
        return this.kidRepository.findById(id).map(this::toModel);
    }

    PagedModel<KidModel> findAll(final Pageable pageable, final PagedResourcesAssembler<Kid> pagedAssembler) {
        final Page<Kid> page = this.visibilityResolver.resolve(pageable);
        return pagedAssembler.toModel(page, this);
    }

    Optional<PagedModel<KidModel>> findByParent(
            final UUID parentId,
            final Pageable pageable,
            final PagedResourcesAssembler<Kid> pagedAssembler
    ) {
        if(! this.personRepository.existsByIdAndParentTrue(parentId)) {
            return Optional.empty();
        }
        final Page<Kid> page = this.kidRepository.findByParentIdOrderByNameAsc(parentId, pageable);
        return Optional.of(pagedAssembler.toModel(page, this));
    }

    KidModel create(final KidRequest request) {
        final Kid  kid     = this.mapper.toEntity(request);
        final UUID subject = AuthenticatedPrincipal.requireCurrentId();
        this.policy.authorizeCreate(subject);
        kid.setParentId(subject);
        final Kid saved = this.kidRepository.save(kid);
        log.debug("Created kid {} under parent {}", saved.getId(), subject);
        return this.toModel(saved);
    }

    @Override
    public KidModel toModel(final @NonNull Kid kid) {
        final KidModel model = this.mapper.toModel(kid);
        model.add(linkTo(methodOn(KidController.class).get(kid.getId())).withSelfRel());
        return model;
    }

    Optional<KidModel> update(final UUID id, final KidPatchRequest request) {
        return this.kidRepository.findById(id).map(kid -> {
            final UUID      newParentId  = this.resolveParent(request.parent(), kid.getParentId());
            final Classroom newClassroom = this.resolveClassroom(request.classroom(), kid.getClassroom());
            this.policy.authorizeUpdate(kid, newParentId, newClassroom);
            this.mapper.update(request, kid, newParentId, newClassroom);
            return this.toModel(this.kidRepository.save(kid));
        });
    }

    private UUID resolveParent(final UUID requested, final UUID current) {
        if(requested == null) {
            return current;
        }
        if(! this.personRepository.existsByIdAndParentTrue(requested)) {
            throw new UnresolvableReferenceException("No parent found with id " + requested);
        }
        return requested;
    }

    private Classroom resolveClassroom(final UUID requested, final Classroom current) {
        if(requested == null) {
            return current;
        }
        return this.classroomRepository.findById(requested).orElseThrow(
                () -> new UnresolvableReferenceException("No classroom found with id " + requested));
    }

    boolean delete(final UUID id) {
        final Optional<Kid> found = this.kidRepository.findById(id);
        if(found.isEmpty()) {
            return false;
        }
        final Kid kid = found.get();
        this.policy.authorizeDelete(kid);
        this.kidRepository.delete(kid);
        return true;
    }

}
