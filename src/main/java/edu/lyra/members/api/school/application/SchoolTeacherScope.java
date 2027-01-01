package edu.lyra.members.api.school.application;

import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.adult.TeacherScope;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import lombok.RequiredArgsConstructor;

/** An application reads the teachers who work at its school. */
@RequiredArgsConstructor
class SchoolTeacherScope
        implements TeacherScope {

    private final StaffMemberRepository staffMemberRepository;

    @Override
    public Set<UUID> teachersOfApplication() {
        return AuthenticatedPrincipal.schoolOfApplication()
                                     .map(this.staffMemberRepository::findTeacherIdsBySchoolId)
                                     .orElseGet(Set::of);
    }
}
