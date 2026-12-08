package edu.lyra.members.api.person.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.exceptions.ParentHasKidsException;
import edu.lyra.members.api.exceptions.TeacherAssignedToClassroomException;
import edu.lyra.members.api.exceptions.TeacherAssignedToSchoolException;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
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
class PersonAdapter
        implements RepresentationModelAssembler<Person, PersonModel> {

    private final PersonRepository      personRepository;
    private final StaffMemberRepository staffMemberRepository;
    private final ClassroomRepository   classroomRepository;
    private final KidRepository         kidRepository;
    private final PersonMapper          mapper;

    Optional<PersonModel> findById(final UUID id) {
        return this.personRepository.findById(id).map(this::toModel);
    }

    @Override
    public PersonModel toModel(final @NonNull Person person) {
        final PersonModel model = this.mapper.toModel(person);
        model.add(linkTo(methodOn(PersonController.class).get(person.getId())).withSelfRel());
        return model;
    }

    PagedModel<PersonModel> findAll(final Pageable pageable, final PagedResourcesAssembler<Person> pagedAssembler) {
        final Page<Person> page = this.personRepository.findAll(pageable);
        return pagedAssembler.toModel(page, this);
    }

    boolean grantParentRole(final UUID id) {
        return this.personRepository.findById(id).map(person -> {
            person.setParent(true);
            this.personRepository.save(person);
            log.debug("Granted the parent role to person {}", id);
            return true;
        }).orElse(false);
    }

    boolean grantTeacherRole(final UUID id) {
        return this.personRepository.findById(id).map(person -> {
            person.setTeacher(true);
            this.personRepository.save(person);
            log.debug("Granted the teacher role to person {}", id);
            return true;
        }).orElse(false);
    }

    boolean revokeParentRole(final UUID id) {
        return this.personRepository.findByIdAndParentTrue(id).map(parent -> {
            final long kids = this.kidRepository.countByParentId(id);
            if(kids > 0) {
                log.debug("Parent {} still has kids; refusing to revoke the parent role", id);
                throw new ParentHasKidsException(
                        ("Parent %s still has %d kid(s) linked; remove or reassign them before revoking the parent " +
                         "role").formatted(id, kids));
            }
            parent.setParent(false);
            this.personRepository.save(parent);
            log.debug("Revoked the parent role from person {}", id);
            return true;
        }).orElse(false);
    }

    boolean revokeTeacherRole(final UUID id) {
        return this.personRepository.findByIdAndTeacherTrue(id).map(teacher -> {
            if(this.classroomRepository.existsByTutorIdOrTeacherIds(id)) {
                log.debug("Teacher {} is still referenced by a classroom; refusing to revoke the teacher role", id);
                throw new TeacherAssignedToClassroomException(
                        ("Teacher %s still tutors or teaches at least one classroom; unassign them before revoking " +
                         "the teacher role").formatted(id));
            }
            if(this.staffMemberRepository.existsById(id)) {
                log.debug("Teacher {} is still assigned to a school; refusing to revoke the teacher role", id);
                throw new TeacherAssignedToSchoolException(
                        "Teacher %s is still assigned to a school; remove them from it before revoking the teacher role"
                                .formatted(id));
            }
            teacher.setTeacher(false);
            this.personRepository.save(teacher);
            log.debug("Revoked the teacher role from person {}", id);
            return true;
        }).orElse(false);
    }

}
