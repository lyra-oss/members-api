package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.person.PersonSummary;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import edu.lyra.members.api.school.exceptions.DirectorNotOnStaffException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages schools and their staff, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class SchoolService {

    private final SchoolRepository      repository;
    private final StaffMemberRepository staffMemberRepository;
    private final PersonDirectory       personDirectory;
    private final ClassroomRepository   classroomRepository;
    private final SchoolMapper          mapper;
    private final SchoolPolicy          policy;

    /**
     * Finds a school by id.
     *
     * @param id the school's id
     *
     * @return the school, if it exists
     */
    public Optional<SchoolView> findById(final UUID id) {
        return this.repository.findById(id).map(this.mapper::toView);
    }

    /**
     * Lists schools.
     *
     * @param pageable the requested page
     *
     * @return the page of schools
     */
    public Page<SchoolView> findAll(final Pageable pageable) {
        return this.repository.findAll(pageable).map(this.mapper::toView);
    }

    /**
     * Finds the school a teacher works at.
     *
     * @param teacherId the teacher's id
     *
     * @return the school, if the teacher is on any school's staff
     */
    public Optional<SchoolView> findByTeacher(final UUID teacherId) {
        return this.staffMemberRepository.findById(teacherId).map(StaffMember::getSchool).map(this.mapper::toView);
    }

    /**
     * Finds the school a classroom belongs to.
     *
     * @param classroomId the classroom's id
     *
     * @return the school, if the classroom exists
     */
    public Optional<SchoolView> findByClassroom(final UUID classroomId) {
        return this.classroomRepository.findById(classroomId).map(Classroom::getSchool).map(this.mapper::toView);
    }

    /**
     * Creates a school.
     *
     * @param command the new school's data
     *
     * @return the created school
     */
    @Transactional
    public SchoolView create(final SchoolCommand command) {
        this.policy.authorizeCreate();
        final School saved = this.repository.save(this.mapper.toEntity(command));
        log.debug("Created school {}", saved.getId());
        return this.mapper.toView(saved);
    }

    /**
     * Updates a school.
     *
     * @param id      the school's id
     * @param command the changes
     *
     * @return the updated school, if it exists
     */
    @Transactional
    public Optional<SchoolView> update(final UUID id, final SchoolCommand command) {
        return this.repository.findById(id).map(school -> {
            this.policy.authorizeUpdate(school);
            this.mapper.update(command, school);
            return this.mapper.toView(this.repository.save(school));
        });
    }

    /**
     * Deletes a school that has neither classrooms nor staff.
     *
     * @param id the school's id
     *
     * @return {@code false} if there is no such school
     */
    @Transactional
    public boolean delete(final UUID id) {
        final Optional<School> found = this.repository.findById(id);
        if(found.isEmpty()) {
            return false;
        }
        final School school = found.get();
        this.policy.authorizeDelete(school);
        this.repository.delete(school);
        return true;
    }

    /**
     * Makes a school the teacher's workplace, moving them there if they worked elsewhere.
     *
     * @param schoolId  the school's id
     * @param teacherId the teacher's id
     *
     * @return {@code false} if there is no such school or teacher
     */
    @Transactional
    public boolean assignTeacher(final UUID schoolId, final UUID teacherId) {
        final Optional<School> school = this.repository.findById(schoolId);
        if(school.isEmpty() || ! this.personDirectory.lockIfTeacher(teacherId)) {
            return false;
        }
        final Optional<StaffMember> current = this.staffMemberRepository.findForUpdate(teacherId);
        this.policy.authorizeStaffAssignment(school.get(), teacherId, current.orElse(null));
        final StaffMember staffMember = current.orElseGet(() -> StaffMember.builder().id(teacherId).build());
        staffMember.setSchool(school.get());
        this.staffMemberRepository.save(staffMember);
        log.debug("Assigned teacher {} to school {}", teacherId, schoolId);
        return true;
    }

    /**
     * Removes a teacher from a school's staff.
     *
     * @param schoolId  the school's id
     * @param teacherId the teacher's id
     *
     * @return {@code false} if the teacher does not work at that school
     */
    @Transactional
    public boolean unassignTeacher(final UUID schoolId, final UUID teacherId) {
        final Optional<StaffMember> found = this.staffMemberRepository.findForUpdate(teacherId)
                .filter(staffMember -> schoolId.equals(staffMember.getSchool().getId()));
        if(found.isEmpty()) {
            return false;
        }
        this.policy.authorizeStaffRemoval(found.get());
        this.staffMemberRepository.delete(found.get());
        log.debug("Removed teacher {} from school {}", teacherId, schoolId);
        return true;
    }

    /**
     * Lists the teachers working at a school.
     *
     * @param schoolId the school's id
     * @param pageable the requested page
     *
     * @return the page of teachers, or empty if there is no such school
     */
    public Optional<Page<PersonSummary>> findTeachers(final UUID schoolId, final Pageable pageable) {
        if(! this.repository.existsById(schoolId)) {
            return Optional.empty();
        }
        final Set<UUID> teacherIds = this.staffMemberRepository.findTeacherIdsBySchoolId(schoolId);
        return Optional.of(this.personDirectory.findTeachers(teacherIds, pageable));
    }

    /**
     * Appoints a member of a school's staff as its director, replacing any previous one.
     *
     * @param schoolId  the school's id
     * @param teacherId the teacher's id
     *
     * @return {@code false} if there is no such school or teacher
     */
    @Transactional
    public boolean appointDirector(final UUID schoolId, final UUID teacherId) {
        final Optional<School> school = this.repository.findById(schoolId);
        if(school.isEmpty() || ! this.personDirectory.lockIfTeacher(teacherId)) {
            return false;
        }
        this.policy.authorizeDirectorChange(school.get());
        final boolean onStaff = this.staffMemberRepository.findForShare(teacherId)
                .map(staffMember -> schoolId.equals(staffMember.getSchool().getId())).orElse(false);
        if(! onStaff) {
            throw new DirectorNotOnStaffException("Teacher %s does not work at this school".formatted(teacherId));
        }
        school.get().setDirectorId(teacherId);
        this.repository.save(school.get());
        log.debug("Appointed teacher {} director of school {}", teacherId, schoolId);
        return true;
    }

    /**
     * Leaves a school without a director.
     *
     * @param schoolId the school's id
     *
     * @return {@code false} if there is no such school or it has no director
     */
    @Transactional
    public boolean removeDirector(final UUID schoolId) {
        final Optional<School> found = this.repository.findById(schoolId)
                .filter(school -> school.getDirectorId() != null);
        if(found.isEmpty()) {
            return false;
        }
        this.policy.authorizeDirectorChange(found.get());
        found.get().setDirectorId(null);
        this.repository.save(found.get());
        log.debug("Removed the director of school {}", schoolId);
        return true;
    }

}
