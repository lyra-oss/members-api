package edu.lyra.members.api.school.application;

import java.util.UUID;

import edu.lyra.members.api.person.Role;
import edu.lyra.members.api.person.RoleRevocationGuard;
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
    public void verifyRevocable(final UUID personId) {
        if(this.classroomRepository.existsByTutorIdOrTeacherIds(personId)) {
            throw new TeacherAssignedToClassroomException(
                    ("Teacher %s still tutors or teaches at least one classroom; unassign them before removing the " +
                     "teacher role").formatted(personId));
        }
        if(this.staffMemberRepository.existsById(personId)) {
            throw new TeacherAssignedToSchoolException(
                    "Teacher %s is still assigned to a school; remove them from it before removing the teacher role"
                            .formatted(personId));
        }
    }

}
