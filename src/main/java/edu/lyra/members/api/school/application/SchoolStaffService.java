package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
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

import static edu.lyra.members.api.config.security.Permission.SCHOOLS_READ;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_UPDATE;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_UPDATE;

/**
 * Manages the staff of schools and who directs them, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class SchoolStaffService {

    private final SchoolRepository      repository;
    private final StaffMemberRepository staffMemberRepository;
    private final AdultDirectory        adultDirectory;

    private final SchoolPolicy policy;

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
        AuthenticatedPrincipal.requirePermission(TEACHERS_UPDATE);
        final Optional<School> school = this.repository.findById(schoolId);
        if(school.isEmpty() || ! this.adultDirectory.lockIfTeacher(teacherId)) {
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
        AuthenticatedPrincipal.requirePermission(TEACHERS_UPDATE);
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
    public Optional<Page<AdultSummary>> findTeachers(final UUID schoolId, final Pageable pageable) {
        AuthenticatedPrincipal.requirePermission(SCHOOLS_READ, TEACHERS_READ);
        if(! AuthenticatedPrincipal.mayRead(schoolId) || ! this.repository.existsById(schoolId)) {
            return Optional.empty();
        }
        final Set<UUID> teacherIds = this.staffMemberRepository.findTeacherIdsBySchoolId(schoolId);
        return Optional.of(this.adultDirectory.findTeachers(teacherIds, pageable));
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
        AuthenticatedPrincipal.requirePermission(SCHOOLS_UPDATE);
        final Optional<School> school = this.repository.findById(schoolId);
        if(school.isEmpty() || ! this.adultDirectory.lockIfTeacher(teacherId)) {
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
     * Leaves a school without a director. Does nothing more if it has none.
     *
     * @param schoolId the school's id
     *
     * @return {@code false} if there is no such school
     */
    @Transactional
    public boolean removeDirector(final UUID schoolId) {
        AuthenticatedPrincipal.requirePermission(SCHOOLS_UPDATE);
        return this.repository.findById(schoolId).map(school -> {
            this.policy.authorizeDirectorChange(school);
            school.setDirectorId(null);
            this.repository.save(school);
            log.debug("Removed the director of school {}", schoolId);
            return true;
        }).orElse(false);
    }

}
