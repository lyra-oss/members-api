package edu.lyra.members.api.kid.application;

import java.util.Objects;
import java.util.UUID;

import edu.lyra.members.api.classroom.domain.Classroom;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.person.domain.PersonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
@RequiredArgsConstructor
class KidPolicy {

    private final PersonRepository personRepository;

    void authorizeCreate(final UUID subject) {
        log.debug("Authorizing kid creation for subject {}", subject);
        if(! this.personRepository.existsByIdAndParentTrue(subject)) {
            throw new AccessDeniedException("Authenticated user cannot register this kid");
        }
    }

    void authorizeUpdate(final Kid kid, final UUID newParentId, final Classroom newClassroom) {
        log.debug("Authorizing update of kid {}", kid.getId());
        if(AuthenticatedPrincipal.isAdmin()) {
            return;
        }
        if(! Objects.equals(kid.getParentId(), newParentId)) {
            throw new AccessDeniedException("Authenticated user cannot bind this kid to a different parent");
        }
        if(! Objects.equals(id(kid.getClassroom()), id(newClassroom))) {
            if(this.isTutorOf(newClassroom)) {
                return;
            }
            throw new AccessDeniedException("Authenticated user cannot enroll this kid into this classroom");
        }
        if(this.isOwnKid(kid) || this.isTutorOf(kid.getClassroom())) {
            return;
        }
        throw new AccessDeniedException("Authenticated user cannot update this kid");
    }

    private static UUID id(final Classroom classroom) {
        return classroom == null ? null : classroom.getId();
    }

    private boolean isTutorOf(final Classroom classroom) {
        if(classroom == null || classroom.getTutorId() == null) {
            return false;
        }
        return AuthenticatedPrincipal.isSelf("teacher", classroom.getTutorId());
    }

    private boolean isOwnKid(final Kid kid) {
        final UUID parentId = kid.getParentId();
        return parentId != null && AuthenticatedPrincipal.isSelf("parent", parentId);
    }

    void authorizeDelete(final Kid kid) {
        log.debug("Authorizing deletion of kid {}", kid.getId());
        if(AuthenticatedPrincipal.isAdmin() || this.isOwnKid(kid) || this.isTutorOf(kid.getClassroom())) {
            return;
        }
        throw new AccessDeniedException("Authenticated user cannot delete this kid");
    }

}
