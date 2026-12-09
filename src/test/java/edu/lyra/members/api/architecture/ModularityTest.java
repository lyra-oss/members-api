package edu.lyra.members.api.architecture;

import edu.lyra.members.api.MembersApiApplication;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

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

}
