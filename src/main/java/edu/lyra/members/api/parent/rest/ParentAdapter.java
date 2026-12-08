package edu.lyra.members.api.parent.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.parent.domain.Parent;
import edu.lyra.members.api.parent.domain.ParentRepository;
import edu.lyra.members.api.person.domain.Person;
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
class ParentAdapter
        implements RepresentationModelAssembler<Parent, ParentModel> {

    private final ParentRepository parentRepository;
    private final KidRepository    kidRepository;
    private final PersonRepository personRepository;
    private final ParentMapper     mapper;
    private final ParentPolicy     policy;

    Optional<ParentModel> findById(final UUID id) {
        return this.parentRepository.findById(id).map(this::toModel);
    }

    PagedModel<ParentModel> findAll(final Pageable pageable, final PagedResourcesAssembler<Parent> pagedAssembler) {
        final Page<Parent> page = this.parentRepository.findAll(pageable);
        return pagedAssembler.toModel(page, this);
    }

    Optional<ParentModel> findByKid(final UUID kidId) {
        return this.kidRepository.findById(kidId).map(Kid::getParent).map(this::toModel);
    }

    ParentModel create(final ParentRequest request) {
        final Parent parent  = this.mapper.toEntity(request);
        final UUID   subject = AuthenticatedPrincipal.requireCurrentId();
        final Person person = this.personRepository.findById(subject).orElseGet(() -> {
            final Person newPerson = parent.getPerson();
            newPerson.setId(subject);
            return newPerson;
        });
        parent.setPerson(person);
        final Parent saved = this.parentRepository.save(parent);
        log.debug("Created parent {}", saved.getId());
        return this.toModel(saved);
    }

    @Override
    public ParentModel toModel(final @NonNull Parent parent) {
        final ParentModel model = this.mapper.toModel(parent);
        model.add(linkTo(methodOn(ParentController.class).get(parent.getId())).withSelfRel());
        return model;
    }

    Optional<ParentModel> update(final UUID id, final ParentPatchRequest request) {
        return this.parentRepository.findById(id).map(parent -> {
            this.policy.authorizeUpdate(parent);
            this.mapper.update(request, parent);
            return this.toModel(this.parentRepository.save(parent));
        });
    }

    boolean delete(final UUID id) {
        final Optional<Parent> found = this.parentRepository.findById(id);
        if(found.isEmpty()) {
            return false;
        }
        final Parent parent = found.get();
        this.policy.authorizeDelete(parent);
        this.parentRepository.delete(parent);
        return true;
    }

    boolean bindKid(final UUID parentId, final UUID kidId) {
        final Optional<Parent> parent = this.parentRepository.findById(parentId);
        final Optional<Kid>    kid    = this.kidRepository.findById(kidId);
        if(parent.isEmpty() || kid.isEmpty()) {
            return false;
        }
        this.policy.authorizeKidBinding(parent.get(), kid.get());
        kid.get().setParent(parent.get());
        this.kidRepository.save(kid.get());
        return true;
    }

}
