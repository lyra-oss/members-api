package edu.lyra.members.api.school.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.classroom.domain.Classroom;
import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMember;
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
class SchoolAdapter
        implements RepresentationModelAssembler<School, SchoolModel> {

    private final SchoolRepository      repository;
    private final StaffMemberRepository staffMemberRepository;
    private final PersonRepository      personRepository;
    private final ClassroomRepository   classroomRepository;
    private final SchoolMapper        mapper;
    private final SchoolPolicy        policy;

    Optional<SchoolModel> findById(final UUID id) {
        return this.repository.findById(id).map(this::toModel);
    }

    PagedModel<SchoolModel> findAll(final Pageable pageable, final PagedResourcesAssembler<School> pagedAssembler) {
        final Page<School> page = this.repository.findAll(pageable);
        return pagedAssembler.toModel(page, this);
    }

    Optional<SchoolModel> findByTeacher(final UUID teacherId) {
        return this.staffMemberRepository.findById(teacherId).map(StaffMember::getSchool).map(this::toModel);
    }

    Optional<SchoolModel> findByClassroom(final UUID classroomId) {
        return this.classroomRepository.findById(classroomId).map(Classroom::getSchool).map(this::toModel);
    }

    SchoolModel create(final SchoolRequest request) {
        final School school = this.mapper.toEntity(request);
        final School saved  = this.repository.save(school);
        log.debug("Created school {}", saved.getId());
        return this.toModel(saved);
    }

    @Override
    public SchoolModel toModel(final @NonNull School school) {
        final SchoolModel model = this.mapper.toModel(school);
        model.add(linkTo(methodOn(SchoolController.class).get(school.getId())).withSelfRel());
        return model;
    }

    Optional<SchoolModel> update(final UUID id, final SchoolRequest request) {
        return this.repository.findById(id).map(school -> {
            this.policy.authorizeUpdate(school);
            this.mapper.update(request, school);
            return this.toModel(this.repository.save(school));
        });
    }

    boolean delete(final UUID id) {
        final Optional<School> found = this.repository.findById(id);
        if(found.isEmpty()) {
            return false;
        }
        final School school = found.get();
        this.policy.authorizeDelete(school);
        this.repository.delete(school);
        return true;
    }

    boolean assignTeacher(final UUID schoolId, final UUID teacherId) {
        final Optional<School> school = this.repository.findById(schoolId);
        if(school.isEmpty() || ! this.personRepository.existsByIdAndTeacherTrue(teacherId)) {
            return false;
        }
        final Optional<StaffMember> current = this.staffMemberRepository.findById(teacherId);
        this.policy.authorizeStaffAssignment(schoolId, teacherId, current.orElse(null));
        final StaffMember staffMember = current.orElseGet(() -> StaffMember.builder().id(teacherId).build());
        staffMember.setSchool(school.get());
        this.staffMemberRepository.save(staffMember);
        log.debug("Assigned teacher {} to school {}", teacherId, schoolId);
        return true;
    }

    boolean unassignTeacher(final UUID schoolId, final UUID teacherId) {
        final Optional<StaffMember> found = this.staffMemberRepository.findById(teacherId)
                .filter(staffMember -> schoolId.equals(staffMember.getSchool().getId()));
        if(found.isEmpty()) {
            return false;
        }
        this.policy.authorizeStaffRemoval(teacherId);
        this.staffMemberRepository.delete(found.get());
        log.debug("Removed teacher {} from school {}", teacherId, schoolId);
        return true;
    }

}
