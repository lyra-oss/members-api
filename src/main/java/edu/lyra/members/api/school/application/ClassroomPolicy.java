package edu.lyra.members.api.school.application;

import java.util.List;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.school.ClassroomDeletionGuard;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

/**
 * Who may manage a classroom: an admin and the director of its school do anything with it, and its tutor anything but
 * deleting it.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor
class ClassroomPolicy {

    private final List<ClassroomDeletionGuard> deletionGuards;

    void authorizeCreate(final School school) {
        log.debug("Authorizing the creation of a classroom at school {}", school.getId());
        if(! isAdminOrDirector(school)) {
            throw new AccessDeniedException("Authenticated user cannot create classrooms at this school");
        }
    }

    private static boolean isAdminOrDirector(final School school) {
        return AuthenticatedPrincipal.isAdmin() || AuthenticatedPrincipal.isSelf("teacher", school.getDirectorId());
    }

    void authorizeUpdate(final Classroom classroom) {
        log.debug("Authorizing update of classroom {}", classroom.getId());
        final boolean mayManage = isAdminOrDirector(classroom.getSchool()) ||
                                  AuthenticatedPrincipal.isSelf("teacher", classroom.getTutorId());
        if(! mayManage) {
            throw new AccessDeniedException("Authenticated user cannot update this classroom");
        }
    }

    void authorizeDelete(final Classroom classroom) {
        log.debug("Authorizing deletion of classroom {}", classroom.getId());
        if(! isAdminOrDirector(classroom.getSchool())) {
            throw new AccessDeniedException("Authenticated user cannot delete this classroom");
        }
        this.deletionGuards.forEach(guard -> guard.verifyDeletable(classroom.getId()));
    }

}
