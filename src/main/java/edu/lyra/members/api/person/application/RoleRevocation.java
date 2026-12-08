package edu.lyra.members.api.person.application;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.person.Role;
import edu.lyra.members.api.person.RoleRevocationGuard;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
class RoleRevocation {

    private final List<RoleRevocationGuard> guards;

    void verify(final UUID personId, final Role role) {
        this.guards.stream().filter(guard -> guard.role() == role)
                   .forEach(guard -> guard.verifyRevocable(personId));
    }

}
