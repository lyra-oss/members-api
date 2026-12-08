package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.school.ClassroomDeletionGuard;
import edu.lyra.members.api.school.domain.Classroom;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
@RequiredArgsConstructor
class ClassroomPolicy {

    private final List<ClassroomDeletionGuard> deletionGuards;

    void authorizeUpdate(final Classroom classroom) {
        log.debug("Authorizing update of classroom {}", classroom.getId());
        if(this.isNotAdminNorTutor(classroom)) {
            throw new AccessDeniedException("Authenticated user cannot update this classroom");
        }
    }

    private boolean isNotAdminNorTutor(final Classroom classroom) {
        return ! (AuthenticatedPrincipal.isAdmin() || this.isTutor(classroom));
    }

    private boolean isTutor(final Classroom classroom) {
        final UUID tutorId = classroom.getTutorId();
        return tutorId != null && AuthenticatedPrincipal.isSelf("teacher", tutorId);
    }

    void authorizeDelete(final Classroom classroom) {
        log.debug("Authorizing deletion of classroom {}", classroom.getId());
        if(this.isNotAdminNorTutor(classroom)) {
            throw new AccessDeniedException("Authenticated user cannot delete this classroom");
        }
        this.deletionGuards.forEach(guard -> guard.verifyDeletable(classroom.getId()));
    }

}
