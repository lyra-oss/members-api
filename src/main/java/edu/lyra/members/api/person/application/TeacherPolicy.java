package edu.lyra.members.api.person.application;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.person.Role;
import edu.lyra.members.api.person.domain.Person;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
@RequiredArgsConstructor
class TeacherPolicy {

    private final RoleRevocation roleRevocation;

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
        this.roleRevocation.verify(teacher.getId(), Role.TEACHER);
    }

}
