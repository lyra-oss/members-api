package edu.lyra.members.api.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import edu.lyra.members.api.TestMembersApiApplication;
import edu.lyra.members.api.config.security.TestClaims;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

/** The rule of {@link VisibilityRulesTest} for the test code, whose classes JUnit runs without their being public. */
@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.OnlyIncludeTests.class)
class TestVisibilityRulesTest {

    /**
     * Cucumber does need what it runs to be public, and the application that developers run is a main class. Other
     * packages use the constants of {@code TestClaims}, which javac copies into them, leaving no trace.
     *
     * <p>Violation: a {@code public} fixture that only the tests of its package extend
     */
    @ArchTest
    static final ArchRule publicTestClassesAreUsedByAnotherPackage =
            classes().that().arePublic().and().areTopLevelClasses()
                     .and(not(resideInAPackage("..cucumber..")))
                     .and(not(belongToAnyOf(TestMembersApiApplication.class, TestClaims.class)))
                     .should(VisibilityRulesTest.beUsedByAnotherPackage());

}
