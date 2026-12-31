package edu.lyra.members.api.architecture;

import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import edu.lyra.members.api.config.security.Permission;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.validation.annotation.Validated;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

/**
 * What a service checks by itself, so that it holds whatever protocol calls it. A controller's own checks are only
 * those of REST.
 */
@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class UseCaseRulesTest {

    /**
     * Every use case asks for a permission.
     *
     * <p>Compliant: {@code TeacherQueryService.findAll} calls {@code requirePermission(TEACHERS_READ)}
     *
     * <p>Violation: a public method of a service that only reads its repository
     */
    @ArchTest
    static final ArchRule everyUseCaseRequiresAPermission =
            methods().that().areDeclaredInClassesThat().haveSimpleNameEndingWith("Service")
                     .and().areDeclaredInClassesThat().resideInAPackage("..application")
                     .and().arePublic().should(new ArchCondition<>("require a permission") {
                         @Override
                         public void check(final JavaMethod method, final ConditionEvents events) {
                             final boolean asks = method.getMethodCallsFromSelf().stream().anyMatch(
                                     call -> "requirePermission".equals(call.getName()));
                             events.add(new SimpleConditionEvent(method, asks && ! permissionsOf(method).isEmpty(),
                                     "%s requires no permission".formatted(method.getFullName())));
                         }
                     });

    /**
     * An endpoint declares exactly the permissions that its use cases ask for, so that REST refuses at its door
     * whoever the service would refuse, and no other.
     *
     * <p>Compliant: {@code GET /schools/{id}/teachers} declares {@code schools.read} and {@code teachers.read}, and
     * {@code SchoolStaffQueryService.findTeachers} requires both
     *
     * <p>Violation: an endpoint that declares one of them only
     */
    @ArchTest
    static final ArchRule endpointsDeclareThePermissionsOfTheirUseCases =
            methods().that().areDeclaredInClassesThat().haveSimpleNameEndingWith("Controller")
                     .and().areAnnotatedWith(SecurityRequirement.class)
                     .should(new ArchCondition<>("declare the permissions their use cases require") {
                         @Override
                         public void check(final JavaMethod endpoint, final ConditionEvents events) {
                             final Set<String> declared = Set.of(
                                     endpoint.getAnnotationOfType(SecurityRequirement.class).scopes());
                             final Set<String> required = endpoint.getMethodCallsFromSelf().stream()
                                     .filter(call -> call.getTargetOwner().getSimpleName().endsWith("Service"))
                                     .flatMap(call -> call.getTarget().resolveMember().stream())
                                     .flatMap(method -> permissionsOf(method).stream())
                                     .collect(Collectors.toSet());
                             events.add(new SimpleConditionEvent(endpoint, declared.equals(required),
                                     "%s declares %s, and its use cases require %s"
                                             .formatted(endpoint.getFullName(), declared, required)));
                         }
                     });

    /**
     * A use case that takes a command validates it.
     *
     * <p>Compliant: {@code @Validated SchoolCommandService.create(@Valid SchoolCommand)}
     *
     * <p>Violation: a command without {@code @Valid}, or a service without {@code @Validated}
     */
    @ArchTest
    static final ArchRule useCasesValidateTheirCommands =
            methods().that().areDeclaredInClassesThat().haveSimpleNameEndingWith("Service").and().arePublic()
                     .should(new ArchCondition<>("validate the commands they take") {
                         @Override
                         public void check(final JavaMethod method, final ConditionEvents events) {
                             final boolean validated = method.getOwner().isAnnotatedWith(Validated.class);
                             method.getParameters().stream()
                                   .filter(parameter -> parameter.getRawType().getSimpleName().endsWith("Command"))
                                   .forEach(parameter -> events.add(new SimpleConditionEvent(method,
                                           validated && parameter.isAnnotatedWith(Valid.class),
                                           "%s does not validate its command".formatted(method.getFullName()))));
                         }
                     });

    /**
     * A command is registered for reflection, so that the native image can read its constraints.
     *
     * <p>Compliant: {@code @RegisterReflectionForBinding(SchoolCommand.class)} on a configuration
     *
     * <p>Violation: a new command that no configuration registers: the native image would accept any value
     */
    @ArchTest
    static final ArchRule commandsAreRegisteredForValidationInTheNativeImage =
            classes().that().haveSimpleNameEndingWith("Command").and().resideInAPackage("..application")
                     .should(new ArchCondition<>("be registered for reflection") {
                         private Set<String> registered = Set.of();

                         @Override
                         public void init(final Collection<JavaClass> commands) {
                             this.registered = registeredForBinding();
                         }

                         @Override
                         public void check(final JavaClass command, final ConditionEvents events) {
                             events.add(new SimpleConditionEvent(command, this.registered.contains(command.getName()),
                                     "%s is not registered for reflection".formatted(command.getName())));
                         }
                     });

    private static Set<String> registeredForBinding() {
        return new ClassFileImporter().importPackages("edu.lyra.members.api").stream()
                .filter(type -> type.isAnnotatedWith(RegisterReflectionForBinding.class))
                .flatMap(type -> Arrays.stream(
                        type.getAnnotationOfType(RegisterReflectionForBinding.class).value()))
                .map(Class::getName).collect(Collectors.toSet());
    }

    static Set<String> permissionsOf(final JavaMethod method) {
        return method.getFieldAccesses().stream()
                     .filter(access -> access.getTargetOwner().isEquivalentTo(Permission.class))
                     .map(access -> Permission.valueOf(access.getTarget().getName()).scope())
                     .collect(Collectors.toSet());
    }

}
