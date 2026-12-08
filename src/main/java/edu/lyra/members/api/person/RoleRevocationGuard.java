package edu.lyra.members.api.person;

import java.util.UUID;

/**
 * Implemented by modules that depend on people holding a role, so that the role cannot be taken away while
 * something still depends on it. Every guard is asked before a role is removed.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public interface RoleRevocationGuard {

    /**
     * Names the role this guard protects.
     *
     * @return the role
     */
    Role role();

    /**
     * Refuses the removal of the guarded role if something still depends on it.
     *
     * @param personId the id of the person losing the role
     *
     * @throws edu.lyra.members.api.exceptions.ConflictException if the role cannot be removed yet
     */
    void verifyRevocable(UUID personId);

}
