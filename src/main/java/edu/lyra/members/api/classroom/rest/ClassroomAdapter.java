package edu.lyra.members.api.classroom.rest;

import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import edu.lyra.members.api.classroom.domain.Classroom;
import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.exceptions.SchoolMismatchException;
import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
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
class ClassroomAdapter
        implements RepresentationModelAssembler<Classroom, ClassroomModel> {

    private final ClassroomRepository classroomRepository;
    private final SchoolRepository    schoolRepository;
    private final PersonRepository    personRepository;
    private final StaffMemberRepository staffMemberRepository;
    private final KidRepository       kidRepository;
    private final ClassroomMapper     mapper;
    private final ClassroomPolicy     policy;

    Optional<ClassroomModel> findById(final UUID id) {
        return this.classroomRepository.findById(id).map(this::toModel);
    }

    PagedModel<ClassroomModel> findAll(
            final Pageable pageable,
            final PagedResourcesAssembler<Classroom> pagedAssembler
    ) {
        final Page<Classroom> page = this.classroomRepository.findAll(pageable);
        return pagedAssembler.toModel(page, this);
    }

    Optional<ClassroomModel> findByKid(final UUID kidId) {
        return this.kidRepository.findById(kidId).map(Kid::getClassroom).map(this::toModel);
    }

    Optional<PagedModel<ClassroomModel>> findBySchool(
            final UUID schoolId,
            final Pageable pageable,
            final PagedResourcesAssembler<Classroom> pagedAssembler
    ) {
        if(! this.schoolRepository.existsById(schoolId)) {
            return Optional.empty();
        }
        final Page<Classroom> page =
                this.classroomRepository.findBySchoolIdOrderByCourseAscGroupAsc(schoolId, pageable);
        return Optional.of(pagedAssembler.toModel(page, this));
    }

    ClassroomModel create(final ClassroomRequest request) {
        final School school = this.schoolRepository.findById(request.school()).orElseThrow(
                () -> new UnresolvableReferenceException("No school found with id " + request.school()));
        final UUID tutorId = request.tutor();
        if(tutorId != null) {
            this.verifyTutor(school, tutorId);
        }
        final Classroom classroom = this.mapper.toEntity(request, school, tutorId);
        final Classroom saved     = this.classroomRepository.save(classroom);
        log.debug("Created classroom {} at school {}", saved.getId(), school.getId());
        return this.toModel(saved);
    }

    private void verifyTutor(final School school, final UUID tutorId) {
        if(! this.personRepository.existsByIdAndTeacherTrue(tutorId)) {
            throw new UnresolvableReferenceException("No teacher found with id " + tutorId);
        }
        this.verifySchoolMembership(school, tutorId);
    }

    private void verifySchoolMembership(final School school, final UUID teacherId) {
        final boolean member = this.staffMemberRepository.findById(teacherId)
                .map(staffMember -> school.getId().equals(staffMember.getSchool().getId())).orElse(false);
        if(! member) {
            throw new SchoolMismatchException(
                    "Teacher %s does not belong to the classroom's school".formatted(teacherId));
        }
    }

    @Override
    public ClassroomModel toModel(final @NonNull Classroom classroom) {
        final ClassroomModel model = this.mapper.toModel(classroom);
        model.add(linkTo(methodOn(ClassroomController.class).get(classroom.getId())).withSelfRel());
        return model;
    }

    Optional<ClassroomModel> update(final UUID id, final ClassroomPatchRequest request) {
        return this.classroomRepository.findById(id).map(classroom -> {
            this.policy.authorizeUpdate(classroom);
            this.mapper.update(request, classroom);
            return this.toModel(this.classroomRepository.save(classroom));
        });
    }

    boolean delete(final UUID id) {
        final Optional<Classroom> found = this.classroomRepository.findById(id);
        if(found.isEmpty()) {
            return false;
        }
        final Classroom classroom = found.get();
        this.policy.authorizeDelete(classroom);
        this.classroomRepository.delete(classroom);
        return true;
    }

    boolean addTeacher(final UUID classroomId, final UUID teacherId) {
        return this.linkTeacher(classroomId, teacherId, (classroom, id) -> classroom.getTeacherIds().add(id));
    }

    private boolean linkTeacher(
            final UUID classroomId,
            final UUID teacherId,
            final BiConsumer<Classroom, UUID> link
    ) {
        final Optional<Classroom> classroom = this.classroomRepository.findById(classroomId);
        if(classroom.isEmpty() || ! this.personRepository.existsByIdAndTeacherTrue(teacherId)) {
            return false;
        }
        this.policy.authorizeUpdate(classroom.get());
        this.verifySchoolMembership(classroom.get().getSchool(), teacherId);
        link.accept(classroom.get(), teacherId);
        this.classroomRepository.save(classroom.get());
        return true;
    }

    boolean setTutor(final UUID classroomId, final UUID teacherId) {
        return this.linkTeacher(classroomId, teacherId, Classroom::setTutorId);
    }

    boolean enrollKid(final UUID classroomId, final UUID kidId) {
        final Optional<Classroom> classroom = this.classroomRepository.findById(classroomId);
        final Optional<Kid>       kid       = this.kidRepository.findById(kidId);
        if(classroom.isEmpty() || kid.isEmpty()) {
            return false;
        }
        this.policy.authorizeUpdate(classroom.get());
        kid.get().setClassroom(classroom.get());
        this.kidRepository.save(kid.get());
        return true;
    }

}
