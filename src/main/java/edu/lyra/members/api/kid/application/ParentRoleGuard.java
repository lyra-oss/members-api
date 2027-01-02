package edu.lyra.members.api.kid.application;

import java.util.Locale;
import java.util.UUID;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.RoleRevocationGuard;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.kid.exceptions.ParentHasKidsException;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
class ParentRoleGuard
        implements RoleRevocationGuard {

    private final KidRepository kidRepository;

    @Override
    public Role role() {
        return Role.PARENT;
    }

    @Override
    public void verifyRevocable(final UUID adultId) {
        final long kids = this.kidRepository.countByParentId(adultId);
        if(kids > 0) {
            throw new ParentHasKidsException(
                    String.format(Locale.ROOT, "Parent %s still has %d kid(s) linked; remove or reassign them " +
                                               "before removing the parent role", adultId, kids));
        }
    }

}
