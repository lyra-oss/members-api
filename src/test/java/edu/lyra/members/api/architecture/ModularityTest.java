package edu.lyra.members.api.architecture;

import edu.lyra.members.api.MembersApiApplication;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

class ModularityTest {

    private static final ApplicationModules MODULES = ApplicationModules.of(MembersApiApplication.class);

    /**
     * No module may reach into another's internal packages, depend on a module it does not declare in its
     * {@code package-info.java}, or take part in a cycle.
     */
    @Test
    void modulesRespectTheirBoundaries() {
        MODULES.verify();
    }

    /**
     * Writes the module diagrams and canvases to {@code target/spring-modulith-docs}, so that the documented structure
     * is always the one in the code.
     */
    @Test
    void documentsTheModules() {
        new Documenter(MODULES).writeDocumentation();
    }

}
