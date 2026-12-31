package edu.lyra.members.api.school;

import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.adult.RoleRevocationGuard;
import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.school.application.SchoolCommand;
import edu.lyra.members.api.school.application.SchoolCommandService;
import edu.lyra.members.api.school.application.SchoolStaffCommandService;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToSchoolException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ApplicationModuleTest(extraIncludes = { "config", "exceptions" })
@Import(TestJwtDecoderConfiguration.class)
@Tag("spring")
class SchoolModuleTest {

    @MockitoBean
    private AdultDirectory adultDirectory;

    @Autowired
    private SchoolCommandService schoolService;
    @Autowired
    private SchoolStaffCommandService schoolStaffService;
    @Autowired
    private RoleRevocationGuard teacherRoleGuard;

    @Test
    void runsWithOnlyTheAdultModulesApiAndGuardsItsTeachers() {
        final UUID teacherId = UUID.randomUUID();
        authenticateAs(UUID.randomUUID(), "admin");
        when(this.adultDirectory.lockIfTeacher(teacherId)).thenReturn(true);
        final UUID schoolId = this.schoolService.create(new SchoolCommand("Gloria Fuertes")).id();
        assertTrue(this.schoolStaffService.assignTeacher(schoolId, teacherId));
        assertThrows(TeacherAssignedToSchoolException.class,
                     () -> this.teacherRoleGuard.verifyRevocable(teacherId));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

}
