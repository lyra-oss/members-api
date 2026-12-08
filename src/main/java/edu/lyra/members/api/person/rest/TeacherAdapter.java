package edu.lyra.members.api.person.rest;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.classroom.domain.Classroom;
import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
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
class TeacherAdapter
        implements RepresentationModelAssembler<Person, TeacherModel> {

    private final PersonRepository      personRepository;
    private final SchoolRepository      schoolRepository;
    private final StaffMemberRepository staffMemberRepository;
    private final ClassroomRepository   classroomRepository;

    private final TeacherMapper mapper;
    private final TeacherPolicy policy;

    Optional<TeacherModel> findById(final UUID id) {
        return this.personRepository.findByIdAndTeacherTrue(id).map(this::toModel);
    }

    PagedModel<TeacherModel> findAll(final Pageable pageable, final PagedResourcesAssembler<Person> pagedAssembler) {
        final Page<Person> page = this.personRepository.findTeachers(pageable);
        return pagedAssembler.toModel(page, this);
    }

    Optional<PagedModel<TeacherModel>> findBySchool(
            final UUID schoolId,
            final Pageable pageable,
            final PagedResourcesAssembler<Person> pagedAssembler
    ) {
        if(! this.schoolRepository.existsById(schoolId)) {
            return Optional.empty();
        }
        final Set<UUID>    teacherIds = this.staffMemberRepository.findTeacherIdsBySchoolId(schoolId);
        final Page<Person> page       = this.personRepository.findTeachersByIdIn(teacherIds, pageable);
        return Optional.of(pagedAssembler.toModel(page, this));
    }

    Optional<PagedModel<TeacherModel>> findByClassroom(
            final UUID classroomId,
            final Pageable pageable,
            final PagedResourcesAssembler<Person> pagedAssembler
    ) {
        return this.classroomRepository.findById(classroomId).map(classroom -> {
            final Page<Person> page =
                    this.personRepository.findTeachersByIdIn(classroom.getTeacherIds(), pageable);
            return pagedAssembler.toModel(page, this);
        });
    }

    Optional<TeacherModel> findTutorOf(final UUID classroomId) {
        return this.classroomRepository.findById(classroomId).map(Classroom::getTutorId)
                                       .flatMap(this.personRepository::findByIdAndTeacherTrue).map(this::toModel);
    }

    TeacherModel create(final TeacherRequest request) {
        final UUID subject = AuthenticatedPrincipal.requireCurrentId();
        final Person person = this.personRepository.findById(subject).orElseGet(() -> {
            final Person newPerson = this.mapper.toEntity(request);
            newPerson.setId(subject);
            return newPerson;
        });
        if(person.isTeacher()) {
            throw new DuplicateKeyException("Person %s is already registered as a teacher".formatted(subject));
        }
        person.setTeacher(true);
        final Person saved = this.personRepository.save(person);
        log.debug("Created teacher {}", saved.getId());
        return this.toModel(saved);
    }

    @Override
    public TeacherModel toModel(final @NonNull Person teacher) {
        final TeacherModel model = this.mapper.toModel(teacher);
        model.add(linkTo(methodOn(TeacherController.class).get(teacher.getId())).withSelfRel());
        return model;
    }

    Optional<TeacherModel> update(final UUID id, final TeacherPatchRequest request) {
        return this.personRepository.findByIdAndTeacherTrue(id).map(teacher -> {
            this.policy.authorizeUpdate(teacher);
            this.mapper.update(request, teacher);
            return this.toModel(this.personRepository.save(teacher));
        });
    }

    boolean delete(final UUID id) {
        final Optional<Person> found = this.personRepository.findByIdAndTeacherTrue(id);
        if(found.isEmpty()) {
            return false;
        }
        final Person teacher = found.get();
        this.policy.authorizeDelete(teacher);
        teacher.setTeacher(false);
        this.personRepository.save(teacher);
        return true;
    }

}
