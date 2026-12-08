package edu.lyra.members.api.kid.application;

import java.util.UUID;

import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.kid.exceptions.ParentHasKidsException;
import edu.lyra.members.api.person.Role;
import edu.lyra.members.api.person.RoleRevocationGuard;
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
    public void verifyRevocable(final UUID personId) {
        final long kids = this.kidRepository.countByParentId(personId);
        if(kids > 0) {
            throw new ParentHasKidsException(
                    "Parent %s still has %d kid(s) linked; remove or reassign them before removing the parent role"
                            .formatted(personId, kids));
        }
    }

}
