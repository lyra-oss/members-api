package edu.lyra.members.api.kid.application;

import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.school.ClassroomDirectory;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * How the authenticated user relates to a kid and to a classroom: as their parent, or as a tutor, teacher or director.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor
class KidRoles {

    private final ClassroomDirectory classroomDirectory;

    boolean isOwnKid(final Kid kid) {
        return AuthenticatedPrincipal.isSelf(kid.getParentId());
    }

    boolean worksWith(final UUID classroomId) {
        return this.isTeacherOf(classroomId) || this.isDirectorOf(classroomId);
    }

    boolean managesRosterOf(final UUID classroomId) {
        return this.isTutorOf(classroomId) || this.isDirectorOf(classroomId);
    }

    boolean isTutorOf(final @Nullable UUID classroomId) {
        return classroomId != null && this.classroomDirectory.tutorOf(classroomId)
                .filter(AuthenticatedPrincipal::isSelf).isPresent();
    }

    private boolean isTeacherOf(final UUID classroomId) {
        return AuthenticatedPrincipal.currentId()
                                     .filter(id -> this.classroomDirectory.isTaughtOrTutoredBy(classroomId, id))
                                     .isPresent();
    }

    private boolean isDirectorOf(final UUID classroomId) {
        return AuthenticatedPrincipal.currentId()
                                     .filter(id -> this.classroomDirectory.isDirectedBy(classroomId, id))
                                     .isPresent();
    }

}
