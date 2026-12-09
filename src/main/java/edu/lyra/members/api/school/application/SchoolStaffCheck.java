package edu.lyra.members.api.school.application;

import java.util.UUID;

import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import edu.lyra.members.api.school.exceptions.SchoolMismatchException;
import lombok.RequiredArgsConstructor;

/**
 * Checks that a teacher works at the school of the classroom they are being linked to.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor
class SchoolStaffCheck {

    private final StaffMemberRepository staffMemberRepository;

    /**
     * Takes a shared lock on the teacher's place on a school's staff and checks it is that school.
     *
     * @param school    the classroom's school
     * @param teacherId the teacher's id
     *
     * @throws SchoolMismatchException if the teacher works elsewhere, or nowhere
     */
    void verifyMember(final School school, final UUID teacherId) {
        final boolean member = this.staffMemberRepository.findForShare(teacherId)
                .map(staffMember -> school.getId().equals(staffMember.getSchool().getId())).orElse(false);
        if(! member) {
            throw new SchoolMismatchException(
                    "Teacher %s does not belong to the classroom's school".formatted(teacherId));
        }
    }

}
