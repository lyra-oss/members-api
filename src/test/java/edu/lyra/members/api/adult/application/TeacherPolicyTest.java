package edu.lyra.members.api.adult.application;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.domain.Adult;
import org.junit.jupiter.api.BeforeEach;

class TeacherPolicyTest
        extends RolePolicyFixture {

    private TeacherPolicy policy;

    @BeforeEach
    void setUp() {
        this.policy = new TeacherPolicy(this.roleRevocation);
    }

    @Override
    Role role() {
        return Role.TEACHER;
    }

    @Override
    String authority() {
        return "teacher";
    }

    @Override
    void authorizeUpdate(final Adult adult) {
        this.policy.authorizeUpdate(adult);
    }

    @Override
    void authorizeDelete(final Adult adult) {
        this.policy.authorizeDelete(adult);
    }

}
