package edu.lyra.members.api.school.application;

import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import edu.lyra.members.api.school.exceptions.SchoolHasReferencesException;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToClassroomException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
@RequiredArgsConstructor
class SchoolPolicy {

    private final ClassroomRepository   classroomRepository;
    private final StaffMemberRepository staffMemberRepository;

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
                    ("School %s still has %d classroom(s) and %d teacher(s) linked; remove them before deleting this " +
                     "school").formatted(school.getId(), classrooms, teachers));
            //@formatter:on
        }
    }

    void authorizeStaffAssignment(final UUID schoolId, final UUID teacherId, final StaffMember current) {
        log.debug("Authorizing assignment of teacher {} to school {}", teacherId, schoolId);
        final boolean moves = current != null && ! schoolId.equals(current.getSchool().getId());
        if(! (AuthenticatedPrincipal.isAdmin() || ! moves && AuthenticatedPrincipal.isSelf("teacher", teacherId))) {
            throw new AccessDeniedException("Authenticated user cannot assign this teacher to this school");
        }
        if(moves) {
            this.verifyNotInAnyClassroom(teacherId);
        }
    }

    private void verifyNotInAnyClassroom(final UUID teacherId) {
        if(this.classroomRepository.existsByTutorIdOrTeacherIds(teacherId)) {
            throw new TeacherAssignedToClassroomException(
                    ("Teacher %s still tutors or teaches at least one classroom; unassign them before removing them " +
                     "from their school").formatted(teacherId));
        }
    }

    void authorizeStaffRemoval(final UUID teacherId) {
        log.debug("Authorizing removal of teacher {} from their school", teacherId);
        if(! (AuthenticatedPrincipal.isAdmin() || AuthenticatedPrincipal.isSelf("teacher", teacherId))) {
            throw new AccessDeniedException("Authenticated user cannot remove this teacher from their school");
        }
        this.verifyNotInAnyClassroom(teacherId);
    }

}
