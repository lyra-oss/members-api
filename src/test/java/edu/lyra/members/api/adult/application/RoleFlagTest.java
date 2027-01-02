package edu.lyra.members.api.adult.application;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A refused registration and the logs name the role, so each flag has to say which one it is. */
class RoleFlagTest {

    @Test
    void namesItsRoleAsAMessageWritesIt() {
        assertEquals("parent", RoleFlag.PARENT.label());
        assertEquals("teacher", RoleFlag.TEACHER.label());
    }

}
