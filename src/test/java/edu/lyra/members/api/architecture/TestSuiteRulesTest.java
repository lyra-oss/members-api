package edu.lyra.members.api.architecture;

import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Tag;
import org.springframework.test.context.BootstrapWith;
import org.springframework.test.context.ContextConfiguration;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.OnlyIncludeTests.class)
class TestSuiteRulesTest {

    /**
     * Every subclass of BaseIT must have a simple name ending in "IT", which is the naming convention the Failsafe
     * plugin uses to discover and run integration tests.
     *
     * <p>Compliant: {@code class AdultControllerIT extends BaseIT}
     *
     * <p>Violation: {@code class AdultControllerTest extends BaseIT} (Failsafe never runs it)
     */
    @ArchTest
    static final ArchRule integrationTestsAreNamedIT =
            classes().that().areAssignableTo("edu.lyra.members.api.BaseIT").should().haveSimpleNameEndingWith("IT")
                     .as("integration tests (subtypes of BaseIT) must be named *IT so Failsafe runs them");

    /**
     * The database is reached through JPA. A test that has to look behind its back uses plain JDBC
     * ({@code Sql}), as JpqlRulesTest asks the same of the application.
     *
     * <p>Violation: a {@code JdbcTemplate} or {@code JdbcTestUtils}
     */
    @ArchTest
    static final ArchRule testsUseNoSpringJdbc =
            noClasses().should().dependOnClassesThat()
                       .resideInAnyPackage("org.springframework.jdbc..", "org.springframework.test.jdbc..");

    /**
     * Every {@code @ArchTest} field must be declared in a class that lives directly in the "architecture" package (not
     * in a sub-package of it), which PIT mutation testing excludes, keeping architecture-rule fields out of scope of
     * mutation coverage and all together in one place.
     *
     * <p>Compliant: {@code @ArchTest} field in {@code edu.lyra.members.api.architecture.NamingRulesTest}
     *
     * <p>Violation: {@code @ArchTest} field in {@code edu.lyra.members.api.adult.AdultRulesTest}
     * (outside the "architecture" package) or in {@code edu.lyra.members.api.architecture.custom.CustomRulesTest} (a
     * sub-package of it)
     */
    @ArchTest
    static final ArchRule archTestsLiveInTheArchitecturePackage =
            fields().that().areAnnotatedWith(ArchTest.class).should().beDeclaredInClassesThat()
                    .resideInAPackage("..architecture")
                    .as("@ArchTest rules must live directly in the 'architecture' package that PIT excludes, " +
                        "not in a sub-package of it");

    /**
     * A test that boots Spring is tagged {@code spring}, which keeps it out of mutation testing: the tests that do not
     * boot it catch the same mutants in a fraction of the time. Integration tests and the Cucumber suite are already
     * left out by name.
     *
     * <p>Compliant: {@code @DataJpaTest @Tag("spring") class PaginationTest}
     *
     * <p>Violation: a {@code @SpringBootTest} class without the tag
     */
    @ArchTest
    static final ArchRule testsThatBootSpringAreTagged =
            //@formatter:off
            classes().that(describe("boot Spring", TestSuiteRulesTest::bootsSpring))
                     .and().areTopLevelClasses()
                     .and().haveSimpleNameNotEndingWith("IT")
                     .and().resideOutsideOfPackage("..cucumber..")
                     .should().beAnnotatedWith(describe("@Tag(\"spring\")",
                             (JavaAnnotation<?> annotation) -> annotation.getRawType().isEquivalentTo(Tag.class) &&
                                     annotation.get("value").filter("spring"::equals).isPresent()));
    //@formatter:on

    private static boolean bootsSpring(final JavaClass javaClass) {
        return javaClass.isMetaAnnotatedWith(BootstrapWith.class) ||
               javaClass.isMetaAnnotatedWith(ContextConfiguration.class);
    }

}
