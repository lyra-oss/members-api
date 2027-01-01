package edu.lyra.members.api.school.application;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;

import edu.lyra.members.api.school.domain.StaffMemberRepository;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateApplicationOf;
import static edu.lyra.members.api.config.security.TestAuthentication.authenticateWithoutAPerson;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SchoolTeacherScopeTest {

    @Mock
    StaffMemberRepository staffMemberRepository;

    @InjectMocks
    SchoolTeacherScope scope;

    @AfterEach
    void forgetTheCaller() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void isTheStaffOfTheApplicationsSchool() {
        final UUID school  = UUID.randomUUID();
        final UUID teacher = UUID.randomUUID();
        authenticateApplicationOf(school);
        when(this.staffMemberRepository.findTeacherIdsBySchoolId(school)).thenReturn(Set.of(teacher));

        assertEquals(Set.of(teacher), this.scope.teachersOfApplication());
    }

    @Test
    void isNobodyWhenTheTokenNamesNoSchool() {
        authenticateWithoutAPerson();

        assertTrue(this.scope.teachersOfApplication().isEmpty());
    }
}
