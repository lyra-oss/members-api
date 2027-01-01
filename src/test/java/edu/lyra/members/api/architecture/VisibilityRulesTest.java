package edu.lyra.members.api.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import edu.lyra.members.api.MembersApiApplication;
import edu.lyra.members.api.config.jpa.DsqlDialectResolver;
import edu.lyra.members.api.config.web.ApiExamples;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

/** A class is no more visible than the code that uses it needs: what only its package uses is not public. */
@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class VisibilityRulesTest {

    /**
     * A public class is used by another package. Tests do not count: they live in the package of what they test. The
     * application's main class, and what Hibernate creates by the name in {@code application.properties}, stay public.
     * So does {@code ApiExamples}: other packages use its constants, which javac copies into them, leaving no trace.
     *
     * <p>Violation: a {@code public} view repository that only the query services of its package ask
     */
    @ArchTest
    static final ArchRule publicClassesAreUsedByAnotherPackage =
            classes().that().arePublic().and().areTopLevelClasses()
                     .and(not(
                             belongToAnyOf(MembersApiApplication.class, ApiExamples.class, DsqlDialectResolver.class)))
                     .should(beUsedByAnotherPackage());

    static ArchCondition<JavaClass> beUsedByAnotherPackage() {
        return new ArchCondition<>("be used by another package") {
            @Override
            public void check(final JavaClass type, final ConditionEvents events) {
                final boolean used = type.getDirectDependenciesToSelf().stream().anyMatch(dependency ->
                        ! dependency.getOriginClass().getPackageName().equals(type.getPackageName()));
                events.add(new SimpleConditionEvent(type, used,
                        "%s is public and only its package uses it".formatted(type.getName())));
            }
        };
    }

}
