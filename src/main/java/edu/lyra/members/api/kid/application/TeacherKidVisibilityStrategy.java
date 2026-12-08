package edu.lyra.members.api.kid.application;

import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.school.ClassroomDirectory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@RequiredArgsConstructor
class TeacherKidVisibilityStrategy
        implements KidVisibilityStrategy {

    private final KidRepository      kidRepository;
    private final ClassroomDirectory classroomDirectory;

    @Override
    public boolean supports() {
        return AuthenticatedPrincipal.hasRole("teacher") && AuthenticatedPrincipal.currentId().isPresent();
    }

    @Override
    public Page<Kid> findVisible(final Pageable pageable) {
        final Set<UUID> classroomIds =
                this.classroomDirectory.classroomsTaughtOrTutoredBy(AuthenticatedPrincipal.requireCurrentId());
        return this.kidRepository.findByClassroomIdInOrderByNameAsc(classroomIds, pageable);
    }

}
