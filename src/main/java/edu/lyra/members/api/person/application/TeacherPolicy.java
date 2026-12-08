package edu.lyra.members.api.person.application;

import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.exceptions.TeacherAssignedToClassroomException;
import edu.lyra.members.api.exceptions.TeacherAssignedToSchoolException;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
@RequiredArgsConstructor
class TeacherPolicy {

    private final ClassroomRepository   classroomRepository;
    private final StaffMemberRepository staffMemberRepository;

    void authorizeUpdate(final Person teacher) {
        log.debug("Authorizing update of teacher {}", teacher.getId());
        if(this.isNotAdminNorSelf(teacher)) {
            throw new AccessDeniedException("Authenticated user cannot update this teacher");
        }
    }

    private boolean isNotAdminNorSelf(final Person teacher) {
        return ! (AuthenticatedPrincipal.isAdmin() || AuthenticatedPrincipal.isSelf("teacher", teacher.getId()));
    }

    void authorizeDelete(final Person teacher) {
        log.debug("Authorizing deletion of teacher {}", teacher.getId());
        if(this.isNotAdminNorSelf(teacher)) {
            throw new AccessDeniedException("Authenticated user cannot delete this teacher");
        }
        if(this.classroomRepository.existsByTutorIdOrTeacherIds(teacher.getId())) {
            throw new TeacherAssignedToClassroomException(
                    ("Teacher %s still tutors or teaches at least one classroom; unassign them before deleting this " +
                     "teacher").formatted(teacher.getId()));
        }
        if(this.staffMemberRepository.existsById(teacher.getId())) {
            throw new TeacherAssignedToSchoolException(
                    "Teacher %s is still assigned to a school; remove them from it before deleting this teacher"
                            .formatted(teacher.getId()));
        }
    }

}
