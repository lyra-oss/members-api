package edu.lyra.members.api.kid.application;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@RequiredArgsConstructor
class TeacherKidVisibilityStrategy
        implements KidVisibilityStrategy {

    private final KidRepository kidRepository;

    @Override
    public boolean supports() {
        return AuthenticatedPrincipal.hasRole("teacher") && AuthenticatedPrincipal.currentId().isPresent();
    }

    @Override
    public Page<Kid> findVisible(final Pageable pageable) {
        return this.kidRepository.findByClassroomTaughtOrTutoredBy(AuthenticatedPrincipal.requireCurrentId(), pageable);
    }

}
