package edu.lyra.members.api.adult.domain;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spring Data repository for {@link Adult}.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Repository
@Transactional
public interface AdultRepository
        extends CrudRepository<Adult, UUID>, ListPagingAndSortingRepository<Adult, UUID> {

    /**
     * Finds the adult with the given id, if they hold the parent role.
     *
     * @param id the adult's id
     *
     * @return the parent, or {@link Optional#empty()} if there is no such adult or they are not a parent
     */
    Optional<Adult> findByIdAndParentTrue(final UUID id);

    /**
     * Finds the adult with the given id, if they hold the teacher role.
     *
     * @param id the adult's id
     *
     * @return the teacher, or {@link Optional#empty()} if there is no such adult or they are not a teacher
     */
    Optional<Adult> findByIdAndTeacherTrue(final UUID id);

    /**
     * Checks whether the adult with the given id holds the parent role.
     *
     * @param id the adult's id
     *
     * @return {@code true} if that adult exists and is a parent
     */
    boolean existsByIdAndParentTrue(final UUID id);

    /**
     * Finds a page of the adults holding the parent role.
     *
     * @param pageable the requested page, in the order of {@link Adult#ORDER}
     *
     * @return the matching page of parents
     */
    Page<Adult> findByParentTrue(final Pageable pageable);

    /**
     * Finds a page of the adults holding the teacher role.
     *
     * @param pageable the requested page, in the order of {@link Adult#ORDER}
     *
     * @return the matching page of teachers
     */
    Page<Adult> findByTeacherTrue(final Pageable pageable);

    /**
     * Finds a page of the teachers among the given adults.
     *
     * @param ids      the ids of the adults to look among
     * @param pageable the requested page, in the order of {@link Adult#ORDER}
     *
     * @return the matching page of teachers
     */
    Page<Adult> findByTeacherTrueAndIdIn(final Collection<UUID> ids, final Pageable pageable);

    /**
     * Finds a parent and keeps the row from losing that role while the caller links something to it.
     *
     * @param id the id to look for
     *
     * @return the row, if it matches, locked until the transaction ends
     */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select p from Adult p where p.id = :id and p.parent = true")
    Optional<Adult> findParentForShare(final @Param("id") UUID id);

    /**
     * Finds a parent about to lose that role, waiting for anything being linked to them.
     *
     * @param id the id to look for
     *
     * @return the row, if it matches, locked until the transaction ends
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Adult p where p.id = :id and p.parent = true")
    Optional<Adult> findParentForUpdate(final @Param("id") UUID id);

    /**
     * Finds a teacher and keeps the row from losing that role while the caller links something to it.
     *
     * @param id the id to look for
     *
     * @return the row, if it matches, locked until the transaction ends
     */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select p from Adult p where p.id = :id and p.teacher = true")
    Optional<Adult> findTeacherForShare(final @Param("id") UUID id);

    /**
     * Finds a teacher about to lose that role, waiting for anything being linked to them.
     *
     * @param id the id to look for
     *
     * @return the row, if it matches, locked until the transaction ends
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Adult p where p.id = :id and p.teacher = true")
    Optional<Adult> findTeacherForUpdate(final @Param("id") UUID id);

}
