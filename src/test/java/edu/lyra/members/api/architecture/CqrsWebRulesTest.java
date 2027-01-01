package edu.lyra.members.api.architecture;

import java.util.List;

import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

/** A safe request (RFC 9110, section 9.2.1) is a query; a request that changes something is a command (CQRS). */
@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class CqrsWebRulesTest {

    /** A {@code GET} runs no command. */
    @ArchTest
    static final ArchRule getRequestsRunNoCommand =
            methods().that().areAnnotatedWith(GetMapping.class).should(reachNo("CommandService"));

    /** A request that changes something answers with what the command wrote, not with what a query reads. */
    @ArchTest
    static final ArchRule otherRequestsRunNoQuery =
            methods().that().areAnnotatedWith(PostMapping.class).or().areAnnotatedWith(PutMapping.class).or()
                     .areAnnotatedWith(PatchMapping.class).or().areAnnotatedWith(DeleteMapping.class)
                     .should(reachNo("QueryService"));

    private static ArchCondition<JavaMethod> reachNo(final String kind) {
        return new ArchCondition<>("reach no " + kind) {
            @Override
            public void check(final JavaMethod handler, final ConditionEvents events) {
                ReachedCalls.from(List.of(handler))
                            .filter(access -> access.getTargetOwner().getSimpleName().endsWith(kind))
                            .forEach(access -> events.add(
                                    SimpleConditionEvent.violated(handler, access.getDescription())));
            }
        };
    }

}
