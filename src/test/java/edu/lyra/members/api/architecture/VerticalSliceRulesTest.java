package edu.lyra.members.api.architecture;

import java.util.Optional;
import java.util.Set;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class VerticalSliceRulesTest {

    private static final String BASE_PACKAGE = "edu.lyra.members.api";

    private static final Set<String> NON_VERTICAL_TOP_LEVEL_PACKAGES = Set.of("config", "exceptions");

    private static final DescribedPredicate<JavaClass> RESIDES_IN_A_VERTICAL_PACKAGE =
            DescribedPredicate.describe("resides in a vertical (aggregate) package",
                                        javaClass -> topLevelPackageOf(javaClass)
                                                .map(top -> ! NON_VERTICAL_TOP_LEVEL_PACKAGES.contains(top))
                                                .orElse(false));

    /**
     * Classes in any "..rest" package must not be public, since they are internal wiring for their vertical slice and
     * should never be referenced directly from other slices.
     *
     * <p>Compliant: {@code class PersonController} in {@code person.rest} (package-private)
     *
     * <p>Violation: {@code public class PersonController} in {@code person.rest}
     */
    @ArchTest
    static final ArchRule restPackagesContainNoPublicClasses =
            noClasses().that().resideInAnyPackage("..rest").should().bePublic();

    /**
     * Classes in the shared "config" package (the "kernel") must not depend on classes that live in a
     * vertical/aggregate package, keeping shared infrastructure free of feature-specific coupling.
     *
     * <p>Compliant: {@code config.web.WebConfiguration} depends only on other {@code config} classes
     * and framework/JDK types
     *
     * <p>Violation: {@code config.SomeConfiguration} imports {@code person.Person}, a class from a
     * vertical (aggregate) package
     */
    @ArchTest
    static final ArchRule kernelPackagesDoNotDependOnVerticalPackages =
            noClasses().that().resideInAPackage(BASE_PACKAGE + ".config..").should()
                       .dependOnClassesThat(RESIDES_IN_A_VERTICAL_PACKAGE);

    private static Optional<String> topLevelPackageOf(final JavaClass javaClass) {
        final String packageName = javaClass.getPackageName();
        final String prefix      = BASE_PACKAGE + ".";
        if(! packageName.startsWith(prefix)) {
            return Optional.empty();
        }
        return Optional.of(packageName.substring(prefix.length()).split("\\.", 2)[0]);
    }

}
