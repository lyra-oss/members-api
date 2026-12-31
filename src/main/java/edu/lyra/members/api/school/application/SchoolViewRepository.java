package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.config.cache.CachedQuery;
import edu.lyra.members.api.school.domain.School;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * The read model of schools: what the queries show of them, selected as it is shown.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Transactional(readOnly = true)
interface SchoolViewRepository extends Repository<School, UUID> {

    String NEW = "select new edu.lyra.members.api.school.application.SchoolView";
    String VIEW = NEW + "(s.id, s.name, s.directorId) from School s";
    String COUNT = "select count(s) from School s";

    /** The school. */
    @CachedQuery
    @Query(VIEW + " where s.id = :id")
    Optional<SchoolView> findById(final @Param("id") UUID id);

    /** The school where the teacher works. */
    @CachedQuery
    @Query(NEW + "(s.school.id, s.school.name, s.school.directorId) from StaffMember s where s.id = :teacherId")
    Optional<SchoolView> findByTeacherId(final @Param("teacherId") UUID teacherId);

    /** The school that the classroom belongs to. */
    @CachedQuery
    @Query(NEW + "(c.school.id, c.school.name, c.school.directorId) from Classroom c where c.id = :classroomId")
    Optional<SchoolView> findByClassroomId(final @Param("classroomId") UUID classroomId);

    /** Every school. */
    @CachedQuery
    @Query(value = VIEW, countQuery = COUNT)
    Page<SchoolView> findAll(final Pageable pageable);

    /** The school, as the only one on a page. */
    @CachedQuery
    @Query(value = VIEW + " where s.id = :id", countQuery = COUNT + " where s.id = :id")
    Page<SchoolView> findPageById(final @Param("id") UUID id, final Pageable pageable);

    /** Whether there is such a school. */
    @CachedQuery
    boolean existsById(final UUID id);

    /** The ids of the school's teachers. */
    @CachedQuery
    @Query("select s.id from StaffMember s where s.school.id = :schoolId")
    Set<UUID> findTeacherIds(final @Param("schoolId") UUID schoolId);

}
