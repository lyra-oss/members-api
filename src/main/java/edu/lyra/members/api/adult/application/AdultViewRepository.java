package edu.lyra.members.api.adult.application;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.config.cache.CachedQuery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * The read model of adults: what the queries show of them, selected as it is shown.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Transactional(readOnly = true)
interface AdultViewRepository extends Repository<Adult, UUID> {

    String VIEW = "select new edu.lyra.members.api.adult.application.AdultView(a.id, a.name, a.surname, a.mail) " +
                  "from Adult a";
    String COUNT = "select count(a) from Adult a";

    /** The adult. */
    @CachedQuery
    @Query(VIEW + " where a.id = :id")
    Optional<AdultView> findById(final @Param("id") UUID id);

    /** The adult, if a parent. */
    @CachedQuery
    @Query(VIEW + " where a.id = :id and a.parent = true")
    Optional<AdultView> findParentById(final @Param("id") UUID id);

    /** The adult, if a teacher. */
    @CachedQuery
    @Query(VIEW + " where a.id = :id and a.teacher = true")
    Optional<AdultView> findTeacherById(final @Param("id") UUID id);

    /** Every adult. */
    @CachedQuery
    @Query(value = VIEW, countQuery = COUNT)
    Page<AdultView> findAll(final Pageable pageable);

    /** Every parent. */
    @CachedQuery
    @Query(value = VIEW + " where a.parent = true", countQuery = COUNT + " where a.parent = true")
    Page<AdultView> findParents(final Pageable pageable);

    /** Every teacher. */
    @CachedQuery
    @Query(value = VIEW + " where a.teacher = true", countQuery = COUNT + " where a.teacher = true")
    Page<AdultView> findTeachers(final Pageable pageable);

    /** The teachers among the given adults. */
    @CachedQuery
    @Query(value = VIEW + " where a.teacher = true and a.id in :ids",
            countQuery = COUNT + " where a.teacher = true and a.id in :ids")
    Page<AdultView> findTeachersByIdIn(final @Param("ids") Collection<UUID> ids, final Pageable pageable);

    /** What other modules list of the teachers among the given adults. */
    @CachedQuery
    @Query(value = "select new edu.lyra.members.api.adult.AdultSummary(a.id, a.name, a.surname, a.mail) " +
                   "from Adult a where a.teacher = true and a.id in :ids",
            countQuery = COUNT + " where a.teacher = true and a.id in :ids")
    Page<AdultSummary> findTeacherSummaries(final @Param("ids") Collection<UUID> ids, final Pageable pageable);

}
