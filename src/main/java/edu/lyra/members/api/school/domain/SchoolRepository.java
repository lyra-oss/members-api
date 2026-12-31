package edu.lyra.members.api.school.domain;

import java.util.UUID;

import edu.lyra.members.api.config.cache.CachedQuery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;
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
        extends CrudRepository<School, UUID>, ListPagingAndSortingRepository<School, UUID> {

    @Override
    @CachedQuery
    Page<School> findAll(final Pageable pageable);

    @Override
    @CachedQuery
    boolean existsById(final UUID id);

}
