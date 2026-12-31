package edu.lyra.members.api.config.cache;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.OneToOne;
import org.junit.jupiter.api.Test;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.TypeHint;
import org.springframework.util.ClassUtils;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The cache writes the values of an entity with Java serialization, which in a native image fails for a type that was
 * not registered, and only when the first such entity is cached.
 */
class CachedValueTypesTest {

    private final RuntimeHints hints = new RuntimeHints();

    CachedValueTypesTest() {
        new CacheRuntimeHints().registerHints(this.hints, this.getClass().getClassLoader());
    }

    @Test
    void letsTheNativeImageWriteEveryValueThatAnEntityHolds() {
        assertThat(valueTypes()).contains(LocalDate.class, LocalDateTime.class, String.class)
                .allSatisfy(type -> assertThat(this.hints.reflection().getTypeHint(type)).as(type.getName())
                        .isNotNull().extracting(TypeHint::hasJavaSerialization).isEqualTo(true));
    }

    private static List<Class<?>> valueTypes() {
        return new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("edu.lyra.members.api").stream()
                .filter(type -> type.isAnnotatedWith(Entity.class) || type.isAnnotatedWith(MappedSuperclass.class)
                        || type.isAnnotatedWith(Embeddable.class))
                .map(JavaClass::reflect)
                .flatMap(type -> Arrays.stream(type.getDeclaredFields()))
                .filter(CachedValueTypesTest::isStoredAsItIs)
                .<Class<?>>map(CachedValueTypesTest::valueType)
                .distinct()
                .toList();
    }

    /** An association is stored as the id of the other entity, which is a value type of that one. */
    private static boolean isStoredAsItIs(final Field field) {
        return !Modifier.isStatic(field.getModifiers()) && !field.getName().startsWith("$$")
                && !field.isAnnotationPresent(ManyToOne.class) && !field.isAnnotationPresent(OneToOne.class);
    }

    /** What a collection holds is cached element by element. */
    private static Class<?> valueType(final Field field) {
        if(field.getGenericType() instanceof final ParameterizedType collection) {
            return (Class<?>) collection.getActualTypeArguments()[0];
        }
        return ClassUtils.resolvePrimitiveIfNecessary(field.getType());
    }

}
