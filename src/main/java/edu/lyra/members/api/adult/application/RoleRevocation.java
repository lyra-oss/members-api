package edu.lyra.members.api.adult.application;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.RoleRevocationGuard;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
class RoleRevocation {

    private final List<RoleRevocationGuard> guards;

    void verify(final UUID adultId, final Role role) {
        this.guards.stream().filter(guard -> guard.role() == role)
                   .forEach(guard -> guard.verifyRevocable(adultId));
    }

}
