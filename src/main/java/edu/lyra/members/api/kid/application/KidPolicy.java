package edu.lyra.members.api.kid.application;

import java.util.Objects;
import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.school.ClassroomDirectory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
@RequiredArgsConstructor
class KidPolicy {

    private final PersonDirectory    personDirectory;
    private final ClassroomDirectory classroomDirectory;

    void authorizeCreate(final UUID subject) {
        log.debug("Authorizing kid creation for subject {}", subject);
        if(! this.personDirectory.lockIfParent(subject)) {
            throw new AccessDeniedException("Authenticated user cannot register this kid");
        }
    }

    void authorizeUpdate(final Kid kid, final UUID newParentId, final UUID newClassroomId) {
        log.debug("Authorizing update of kid {}", kid.getId());
        if(AuthenticatedPrincipal.isAdmin()) {
            return;
        }
        if(! Objects.equals(kid.getParentId(), newParentId)) {
            throw new AccessDeniedException("Authenticated user cannot bind this kid to a different parent");
        }
        if(! Objects.equals(kid.getClassroomId(), newClassroomId)) {
            if(this.isTutorOf(newClassroomId)) {
                return;
            }
            throw new AccessDeniedException("Authenticated user cannot enroll this kid into this classroom");
        }
        if(this.isOwnKid(kid) || this.isTutorOf(kid.getClassroomId())) {
            return;
        }
        throw new AccessDeniedException("Authenticated user cannot update this kid");
    }

    private boolean isTutorOf(final UUID classroomId) {
        return classroomId != null && this.classroomDirectory.tutorOf(classroomId)
                .map(tutorId -> AuthenticatedPrincipal.isSelf("teacher", tutorId)).orElse(false);
    }

    private boolean isOwnKid(final Kid kid) {
        final UUID parentId = kid.getParentId();
        return parentId != null && AuthenticatedPrincipal.isSelf("parent", parentId);
    }

    void authorizeDelete(final Kid kid) {
        log.debug("Authorizing deletion of kid {}", kid.getId());
        if(AuthenticatedPrincipal.isAdmin() || this.isOwnKid(kid) || this.isTutorOf(kid.getClassroomId())) {
            return;
        }
        throw new AccessDeniedException("Authenticated user cannot delete this kid");
    }

    void authorizeBinding(final Kid kid, final UUID parentId) {
        log.debug("Authorizing binding of kid {} to parent {}", kid.getId(), parentId);
        if(AuthenticatedPrincipal.isAdmin()) {
            return;
        }
        if(AuthenticatedPrincipal.isSelf("parent", parentId) && this.wasCreatedByCurrentPrincipal(kid)) {
            return;
        }
        throw new AccessDeniedException("Authenticated user cannot bind this kid to this parent");
    }

    private boolean wasCreatedByCurrentPrincipal(final Kid kid) {
        return AuthenticatedPrincipal.currentId().map(id -> id.toString().equals(kid.getCreatedBy())).orElse(false);
    }

    void authorizeRosterChange(final UUID classroomId) {
        log.debug("Authorizing a change to the roster of classroom {}", classroomId);
        if(! (AuthenticatedPrincipal.isAdmin() || this.isTutorOf(classroomId) || this.isDirectorOf(classroomId))) {
            throw new AccessDeniedException("Authenticated user cannot update this classroom");
        }
    }

    void authorizeClassroomListing(final UUID classroomId) {
        log.debug("Authorizing the listing of the kids of classroom {}", classroomId);
        if(! (AuthenticatedPrincipal.isAdmin() || this.worksWith(classroomId))) {
            throw new AccessDeniedException("Authenticated user cannot list the kids of this classroom");
        }
    }

    private boolean worksWith(final UUID classroomId) {
        return this.isTeacherOf(classroomId) || this.isDirectorOf(classroomId);
    }

    private boolean isDirectorOf(final UUID classroomId) {
        return AuthenticatedPrincipal.hasRole("teacher") && AuthenticatedPrincipal.currentId()
                .map(personId -> this.classroomDirectory.isDirectedBy(classroomId, personId))
                .orElse(false);
    }

    private boolean isTeacherOf(final UUID classroomId) {
        return AuthenticatedPrincipal.hasRole("teacher") && AuthenticatedPrincipal.currentId()
                .map(teacherId -> this.classroomDirectory.isTaughtOrTutoredBy(classroomId, teacherId))
                .orElse(false);
    }

    void authorizeRead(final Kid kid) {
        log.debug("Authorizing the reading of kid {}", kid.getId());
        if(AuthenticatedPrincipal.isAdmin() || this.isOwnKid(kid)) {
            return;
        }
        final UUID classroomId = kid.getClassroomId();
        if(classroomId == null || ! this.worksWith(classroomId)) {
            throw new AccessDeniedException("Authenticated user cannot read this kid");
        }
    }

    void authorizeParentListing(final UUID parentId) {
        log.debug("Authorizing the listing of the kids of parent {}", parentId);
        if(! (AuthenticatedPrincipal.isAdmin() || AuthenticatedPrincipal.isSelf("parent", parentId))) {
            throw new AccessDeniedException("Authenticated user cannot list the kids of this parent");
        }
    }

}
