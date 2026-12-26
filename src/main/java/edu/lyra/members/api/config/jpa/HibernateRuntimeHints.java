package edu.lyra.members.api.config.jpa;

import java.util.UUID;

import org.jspecify.annotations.Nullable;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;

/**
 * Registers native-image reflection and resource access this application needs from
 * {@code org.hibernate.orm:hibernate-core} that isn't (yet) covered by the GraalVM Reachability Metadata Repository for
 * this Hibernate version, nor by Hibernate's own {@code hibernate-graalvm} module (whose {@code GraalVMStaticFeature}
 * doesn't touch any of the four categories below). Hibernate reaches every one of them by name at boot time rather than
 * by a direct reference, so native-image's static analysis has no way to know they're needed without this.
 *
 * <p>{@link HibernateHintTargets#GENERATED_LOGGER_CLASSES}: the {@code *_$logger} classes JBoss Logging's annotation
 * processor generates, at compile time, for every {@code @MessageLogger} interface Hibernate declares (e.g.
 * {@code CoreMessageLogger_$logger}, {@code JpaLogger_$logger}). {@code org.jboss.logging.Logger} looks these up by
 * name ({@code MethodHandles.Lookup#findClass}); left unregistered, the first one touched fails with
 * {@code IllegalArgumentException: Invalid logger interface ... (implementation not found)}.
 *
 * <p>{@link HibernateHintTargets#DEFAULT_STRATEGY_CLASSES}: every strategy implementation hibernate-core's own
 * {@code StrategySelectorBuilder} registers as a short-name default (naming strategies, column-ordering strategies,
 * multi-table mutation/insert strategies, the cache keys factory, transaction coordinator builders, JSON/XML format
 * mappers). {@code StrategySelectorImpl} resolves these via {@code Class#getDeclaredConstructor().newInstance()} the
 * first time each category is actually needed; left unregistered, that fails with
 * {@code NoSuchMethodException: <the class>.<init>()}.
 *
 * <p>{@link HibernateHintTargets#XML_SCHEMA_RESOURCES}: every DTD/XSD hibernate-core ships for its boot-time XML
 * infrastructure.
 * {@code LocalXmlResourceResolver}'s static initializer resolves every one of these as a classpath resource while
 * building the {@code EntityManagerFactory} - unconditionally, whether or not the application has any XML entity
 * mappings - so native-image needs them all bundled as resources, not registered as reflection targets; left
 * unregistered, that fails with {@code XmlInfrastructureException: Unable to locate schema [...] via classpath}.
 *
 * <p>{@code UUID[]}: every entity persister's {@code MultiIdEntityLoaderArrayParam} reflectively instantiates an
 * array of the entity id type - {@code UUID} for every entity in this application - while preparing that persister's
 * loaders, itself an unconditional step of {@code SessionFactoryImpl} construction; left unregistered, that fails with
 * {@code MissingReflectionRegistrationError: Cannot reflectively instantiate the array class 'java.util.UUID[]'}.
 *
 * @author Esteban Cristóbal Rodríguez
 */
class HibernateRuntimeHints
        implements RuntimeHintsRegistrar {

    @Override
    public void registerHints(final RuntimeHints hints, final @Nullable ClassLoader classLoader) {
        final MemberCategory invokeConstructors = MemberCategory.INVOKE_DECLARED_CONSTRUCTORS;
        for(final String className : HibernateHintTargets.GENERATED_LOGGER_CLASSES) {
            hints.reflection().registerTypeIfPresent(classLoader, className, invokeConstructors);
        }
        for(final String className : HibernateHintTargets.DEFAULT_STRATEGY_CLASSES) {
            hints.reflection().registerTypeIfPresent(classLoader, className, invokeConstructors);
        }
        for(final String resource : HibernateHintTargets.XML_SCHEMA_RESOURCES) {
            hints.resources().registerPatternIfPresent(classLoader, resource, hint -> hint.includes(resource));
        }
        hints.reflection().registerType(UUID[].class);
    }

}
