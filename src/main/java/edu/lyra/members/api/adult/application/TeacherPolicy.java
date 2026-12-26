package edu.lyra.members.api.adult.application;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
@RequiredArgsConstructor
class TeacherPolicy {

    private final RoleRevocation roleRevocation;

    void authorizeRegistration(final Adult adult) {
        log.debug("Authorizing the registration of adult {} as a teacher", adult.getId());
        if(adult.isTeacherRevoked()) {
            throw new AccessDeniedException("An admin removed the teacher role: only an admin gives it back");
        }
    }

    void authorizeUpdate(final Adult teacher) {
        log.debug("Authorizing update of teacher {}", teacher.getId());
        if(this.isNotAdminNorSelf(teacher)) {
            throw new AccessDeniedException("Authenticated user cannot update this teacher");
        }
    }

    private boolean isNotAdminNorSelf(final Adult teacher) {
        return ! (AuthenticatedPrincipal.isAdmin() || AuthenticatedPrincipal.isSelf(teacher.getId()));
    }

    void authorizeDelete(final Adult teacher) {
        log.debug("Authorizing deletion of teacher {}", teacher.getId());
        if(this.isNotAdminNorSelf(teacher)) {
            throw new AccessDeniedException("Authenticated user cannot delete this teacher");
        }
        this.roleRevocation.verify(teacher.getId(), Role.TEACHER);
    }

}
