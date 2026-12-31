package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_READ;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;

/**
 * Reads the tutor and the teaching staff of a classroom, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class ClassroomStaffQueryService {

    private final ClassroomRepository classroomRepository;
    private final AdultDirectory      adultDirectory;

    /**
     * Lists a classroom's teaching staff.
     *
     * @param classroomId the classroom's id
     * @param pageable    the requested page
     *
     * @return the page of teachers, or empty if there is no such classroom
     */
    public Optional<Page<AdultSummary>> findTeachers(final UUID classroomId, final Pageable pageable) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_READ, TEACHERS_READ);
        return this.classroomRepository.findById(classroomId)
                                       .filter(classroom -> AuthenticatedPrincipal.mayRead(
                                               classroom.getSchool().getId()))
                                       .map(classroom -> this.adultDirectory.findTeachers(classroom.getTeacherIds(),
                                                                                          pageable));
    }

}
