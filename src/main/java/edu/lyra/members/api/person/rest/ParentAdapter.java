package edu.lyra.members.api.person.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.dao.DuplicateKeyException;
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
        implements RepresentationModelAssembler<Person, ParentModel> {

    private final PersonRepository personRepository;
    private final KidRepository    kidRepository;
    private final ParentMapper     mapper;
    private final ParentPolicy     policy;

    Optional<ParentModel> findById(final UUID id) {
        return this.personRepository.findByIdAndParentTrue(id).map(this::toModel);
    }

    PagedModel<ParentModel> findAll(final Pageable pageable, final PagedResourcesAssembler<Person> pagedAssembler) {
        final Page<Person> page = this.personRepository.findParents(pageable);
        return pagedAssembler.toModel(page, this);
    }

    Optional<ParentModel> findByKid(final UUID kidId) {
        return this.kidRepository.findById(kidId).map(Kid::getParentId)
                                 .flatMap(this.personRepository::findByIdAndParentTrue).map(this::toModel);
    }

    ParentModel create(final ParentRequest request) {
        final UUID subject = AuthenticatedPrincipal.requireCurrentId();
        final Person person = this.personRepository.findById(subject).orElseGet(() -> {
            final Person newPerson = this.mapper.toEntity(request);
            newPerson.setId(subject);
            return newPerson;
        });
        if(person.isParent()) {
            throw new DuplicateKeyException("Person %s is already registered as a parent".formatted(subject));
        }
        person.setParent(true);
        final Person saved = this.personRepository.save(person);
        log.debug("Created parent {}", saved.getId());
        return this.toModel(saved);
    }

    @Override
    public ParentModel toModel(final @NonNull Person parent) {
        final ParentModel model = this.mapper.toModel(parent);
        model.add(linkTo(methodOn(ParentController.class).get(parent.getId())).withSelfRel());
        return model;
    }

    Optional<ParentModel> update(final UUID id, final ParentPatchRequest request) {
        return this.personRepository.findByIdAndParentTrue(id).map(parent -> {
            this.policy.authorizeUpdate(parent);
            this.mapper.update(request, parent);
            return this.toModel(this.personRepository.save(parent));
        });
    }

    boolean delete(final UUID id) {
        final Optional<Person> found = this.personRepository.findByIdAndParentTrue(id);
        if(found.isEmpty()) {
            return false;
        }
        final Person parent = found.get();
        this.policy.authorizeDelete(parent);
        parent.setParent(false);
        this.personRepository.save(parent);
        return true;
    }

    boolean bindKid(final UUID parentId, final UUID kidId) {
        final Optional<Person> parent = this.personRepository.findByIdAndParentTrue(parentId);
        final Optional<Kid>    kid    = this.kidRepository.findById(kidId);
        if(parent.isEmpty() || kid.isEmpty()) {
            return false;
        }
        this.policy.authorizeKidBinding(parent.get(), kid.get());
        kid.get().setParentId(parentId);
        this.kidRepository.save(kid.get());
        return true;
    }

}
