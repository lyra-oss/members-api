package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.SCHOOLS_READ;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;

/**
 * Reads the staff and the director of a school, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class SchoolStaffQueryService {

    private final SchoolRepository      repository;
    private final StaffMemberRepository staffMemberRepository;
    private final AdultDirectory        adultDirectory;

    /**
     * Lists the teachers working at a school.
     *
     * @param schoolId the school's id
     * @param pageable the requested page
     *
     * @return the page of teachers, or empty if there is no such school
     */
    public Optional<Page<AdultSummary>> findTeachers(final UUID schoolId, final Pageable pageable) {
        AuthenticatedPrincipal.requirePermission(SCHOOLS_READ, TEACHERS_READ);
        if(! AuthenticatedPrincipal.mayRead(schoolId) || ! this.repository.existsById(schoolId)) {
            return Optional.empty();
        }
        final Set<UUID> teacherIds = this.staffMemberRepository.findTeacherIdsBySchoolId(schoolId);
        return Optional.of(this.adultDirectory.findTeachers(teacherIds, pageable));
    }

}
