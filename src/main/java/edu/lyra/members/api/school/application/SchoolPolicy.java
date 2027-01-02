package edu.lyra.members.api.school.application;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import edu.lyra.members.api.school.exceptions.SchoolHasReferencesException;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToClassroomException;
import edu.lyra.members.api.school.exceptions.TeacherIsDirectorException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
@RequiredArgsConstructor
class SchoolPolicy {

    private final ClassroomRepository   classroomRepository;
    private final StaffMemberRepository staffMemberRepository;

    void authorizeCreate() {
        log.debug("Authorizing the creation of a school");
        if(! AuthenticatedPrincipal.isAdmin()) {
            throw new AccessDeniedException("Authenticated user cannot create schools");
        }
    }

    void authorizeUpdate(final School school) {
        log.debug("Authorizing update of school {}", school.getId());
        if(! AuthenticatedPrincipal.isAdmin()) {
            throw new AccessDeniedException("Authenticated user cannot update this school");
        }
    }

    void authorizeDelete(final School school) {
        log.debug("Authorizing deletion of school {}", school.getId());
        if(! AuthenticatedPrincipal.isAdmin()) {
            throw new AccessDeniedException("Authenticated user cannot delete this school");
        }
        final long classrooms = this.classroomRepository.countBySchoolId(school.getId());
        final long teachers   = this.staffMemberRepository.countBySchoolId(school.getId());
        if(classrooms > 0 || teachers > 0) {
            //@formatter:off
            throw new SchoolHasReferencesException(
                    String.format(Locale.ROOT, "School %s still has %d classroom(s) and %d teacher(s) linked; " +
                                               "remove them before deleting this school",
                                  school.getId(), classrooms, teachers));
            //@formatter:on
        }
    }

    void authorizeStaffAssignment(final School school, final UUID teacherId, final @Nullable StaffMember current) {
        log.debug("Authorizing assignment of teacher {} to school {}", teacherId, school.getId());
        final Optional<School> left = Optional.ofNullable(current).map(StaffMember::getSchool)
                                              .filter(workplace -> ! school.getId().equals(workplace.getId()));
        if(! (AuthenticatedPrincipal.isAdmin() || left.isEmpty() && this.isSelfOrDirector(teacherId, school))) {
            throw new AccessDeniedException("Authenticated user cannot assign this teacher to this school");
        }
        left.ifPresent(workplace -> this.verifyFreeToLeave(workplace, teacherId));
    }

    private boolean isSelfOrDirector(final UUID teacherId, final School school) {
        return AuthenticatedPrincipal.isSelf(teacherId) ||
               AuthenticatedPrincipal.isSelf(school.getDirectorId());
    }

    private void verifyFreeToLeave(final School school, final UUID teacherId) {
        if(teacherId.equals(school.getDirectorId())) {
            throw new TeacherIsDirectorException(
                    "Teacher %s directs this school; remove that appointment before taking them off its staff"
                            .formatted(teacherId));
        }
        if(! this.classroomRepository.findIdsTaughtOrTutoredBy(teacherId).isEmpty()) {
            throw new TeacherAssignedToClassroomException(
                    ("Teacher %s still tutors or teaches at least one classroom; unassign them before removing them " +
                     "from their school").formatted(teacherId));
        }
    }

    void authorizeStaffRemoval(final StaffMember staffMember) {
        final UUID teacherId = staffMember.getId();
        log.debug("Authorizing removal of teacher {} from their school", teacherId);
        if(! (AuthenticatedPrincipal.isAdmin() || this.isSelfOrDirector(teacherId, staffMember.getSchool()))) {
            throw new AccessDeniedException("Authenticated user cannot remove this teacher from their school");
        }
        this.verifyFreeToLeave(staffMember.getSchool(), teacherId);
    }

    void authorizeDirectorChange(final School school) {
        log.debug("Authorizing a change of director of school {}", school.getId());
        if(! AuthenticatedPrincipal.isAdmin()) {
            throw new AccessDeniedException("Authenticated user cannot change the director of this school");
        }
    }

}
