package edu.lyra.members.api.person.domain;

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
 * Spring Data repository for {@link Person}.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Repository
@Transactional
public interface PersonRepository
        extends CrudRepository<Person, UUID>, ListPagingAndSortingRepository<Person, UUID> {

    /**
     * Finds the person with the given email address, if any.
     *
     * @param mail the email address to search for
     *
     * @return the matching person, or {@link Optional#empty()} if none exists
     */
    Optional<Person> findByMail(final String mail);

    /**
     * Finds the person with the given id, if they hold the parent role.
     *
     * @param id the person's id
     *
     * @return the parent, or {@link Optional#empty()} if there is no such person or they are not a parent
     */
    Optional<Person> findByIdAndParentTrue(final UUID id);

    /**
     * Finds the person with the given id, if they hold the teacher role.
     *
     * @param id the person's id
     *
     * @return the teacher, or {@link Optional#empty()} if there is no such person or they are not a teacher
     */
    Optional<Person> findByIdAndTeacherTrue(final UUID id);

    /**
     * Checks whether the person with the given id holds the parent role.
     *
     * @param id the person's id
     *
     * @return {@code true} if that person exists and is a parent
     */
    boolean existsByIdAndParentTrue(final UUID id);

    /**
     * Finds a page of the persons holding the parent role.
     *
     * <p>Ordered by name, then surname, then id. The id is the primary key, so the order is total: without one,
     * nothing obliges the database to produce the same order for each page's query, and {@code LIMIT}/{@code OFFSET}
     * can then return a row on two pages and skip it on a third.
     *
     * @param pageable the requested page
     *
     * @return the matching page of parents
     */
    @Query(
            value = "select p from Person p where p.parent = true order by p.name, p.surname, p.id",
            countQuery = "select count(p) from Person p where p.parent = true"
    )
    Page<Person> findParents(final Pageable pageable);

    /**
     * Finds a page of the persons holding the teacher role, in the same total order as {@link #findParents}.
     *
     * @param pageable the requested page
     *
     * @return the matching page of teachers
     */
    @Query(
            value = "select p from Person p where p.teacher = true order by p.name, p.surname, p.id",
            countQuery = "select count(p) from Person p where p.teacher = true"
    )
    Page<Person> findTeachers(final Pageable pageable);

    /**
     * Finds a page of the teachers among the given persons, in the same total order as {@link #findParents}.
     *
     * @param ids      the ids of the persons to look among
     * @param pageable the requested page
     *
     * @return the matching page of teachers
     */
    @Query(
            value = "select p from Person p where p.teacher = true and p.id in :ids " +
                    "order by p.name, p.surname, p.id",
            countQuery = "select count(p) from Person p where p.teacher = true and p.id in :ids"
    )
    Page<Person> findTeachersByIdIn(final @Param("ids") Collection<UUID> ids, final Pageable pageable);

    /**
     * Finds a parent and keeps the row from losing that role while the caller links something to it.
     *
     * @param id the id to look for
     *
     * @return the row, if it matches, locked until the transaction ends
     */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select p from Person p where p.id = :id and p.parent = true")
    Optional<Person> findParentForShare(final @Param("id") UUID id);

    /**
     * Finds a parent about to lose that role, waiting for anything being linked to them.
     *
     * @param id the id to look for
     *
     * @return the row, if it matches, locked until the transaction ends
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Person p where p.id = :id and p.parent = true")
    Optional<Person> findParentForUpdate(final @Param("id") UUID id);

    /**
     * Finds a teacher and keeps the row from losing that role while the caller links something to it.
     *
     * @param id the id to look for
     *
     * @return the row, if it matches, locked until the transaction ends
     */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select p from Person p where p.id = :id and p.teacher = true")
    Optional<Person> findTeacherForShare(final @Param("id") UUID id);

    /**
     * Finds a teacher about to lose that role, waiting for anything being linked to them.
     *
     * @param id the id to look for
     *
     * @return the row, if it matches, locked until the transaction ends
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Person p where p.id = :id and p.teacher = true")
    Optional<Person> findTeacherForUpdate(final @Param("id") UUID id);

}
