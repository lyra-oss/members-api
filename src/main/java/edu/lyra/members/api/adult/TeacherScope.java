package edu.lyra.members.api.adult;

import java.util.Set;
import java.util.UUID;

/**
 * The teachers that an application calling on its own behalf reads. Who works where is not this module's: the module
 * that knows implements it. With no implementation, an application reads no teacher.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@FunctionalInterface
public interface TeacherScope {

    /**
     * @return the ids of the teachers that the application calling may read
     */
    Set<UUID> teachersOfApplication();
}
