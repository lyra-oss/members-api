package edu.lyra.members.api.school.domain;

import java.util.Set;
import java.util.UUID;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spring Data repository for {@link StaffMember}.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Repository
@Transactional
public interface StaffMemberRepository
        extends CrudRepository<StaffMember, UUID> {

    /**
     * Finds the ids of the teachers working at the given school.
     *
     * @param schoolId the school's id
     *
     * @return the ids of the school's teachers
     */
    @Query("select s.id from StaffMember s where s.school.id = :schoolId")
    Set<UUID> findTeacherIdsBySchoolId(final @Param("schoolId") UUID schoolId);

    /**
     * Counts the teachers at the given school.
     *
     * <p>Callers that only need to know whether a school still has teachers must use this instead of loading them,
     * so the database answers with a count rather than the application loading every row.
     *
     * @param schoolId the school's id
     *
     * @return the number of teachers at that school
     */
    long countBySchoolId(final UUID schoolId);

}
