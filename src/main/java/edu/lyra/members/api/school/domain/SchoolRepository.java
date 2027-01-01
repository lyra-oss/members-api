package edu.lyra.members.api.school.domain;

import java.util.UUID;

import edu.lyra.members.api.config.cache.CachedQuery;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spring Data repository for {@link School}.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Repository
@Transactional
public interface SchoolRepository
        extends CrudRepository<School, UUID> {

    @Override
    @CachedQuery
    boolean existsById(final UUID id);

}
