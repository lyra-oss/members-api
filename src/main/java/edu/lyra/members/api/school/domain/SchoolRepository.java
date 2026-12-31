package edu.lyra.members.api.school.domain;

import java.util.UUID;

import edu.lyra.members.api.config.cache.CachedQuery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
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

    /**
     * The page of one school, for a caller who reads no other.
     *
     * @param id       the school's id
     * @param pageable the page asked for
     *
     * @return the school on its first page, and nothing on the others
     */
    @CachedQuery
    @Query(value = "select s from School s where s.id = :id",
            countQuery = "select count(s) from School s where s.id = :id")
    Page<School> findPageById(final @Param("id") UUID id, final Pageable pageable);

}
