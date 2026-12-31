package edu.lyra.members.api.kid.domain;

import java.util.UUID;

import edu.lyra.members.api.config.cache.CachedQuery;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spring Data repository for {@link Kid}.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Repository
@Transactional
public interface KidRepository
        extends CrudRepository<Kid, UUID> {

    /**
     * Counts the kids linked to the given parent, without loading them.
     *
     * @param parentId the parent's id
     *
     * @return the number of kids linked to that parent
     */
    @CachedQuery
    long countByParentId(final UUID parentId);

    /**
     * Counts the kids enrolled in the given classroom, without loading them.
     *
     * @param classroomId the classroom's id
     *
     * @return the number of kids enrolled in that classroom
     */
    @CachedQuery
    long countByClassroomId(final UUID classroomId);

}
