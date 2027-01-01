package edu.lyra.members.api.school.application;

import java.util.UUID;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.RoleRevocationGuard;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToClassroomException;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToSchoolException;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
class TeacherRoleGuard
        implements RoleRevocationGuard {

    private final ClassroomRepository   classroomRepository;
    private final StaffMemberRepository staffMemberRepository;

    @Override
    public Role role() {
        return Role.TEACHER;
    }

    @Override
    public void verifyRevocable(final UUID adultId) {
        if(! this.classroomRepository.findIdsTaughtOrTutoredBy(adultId).isEmpty()) {
            throw new TeacherAssignedToClassroomException(
                    ("Teacher %s still tutors or teaches at least one classroom; unassign them before removing the " +
                     "teacher role").formatted(adultId));
        }
        if(this.staffMemberRepository.existsById(adultId)) {
            throw new TeacherAssignedToSchoolException(
                    "Teacher %s is still assigned to a school; remove them from it before removing the teacher role"
                            .formatted(adultId));
        }
    }

}
