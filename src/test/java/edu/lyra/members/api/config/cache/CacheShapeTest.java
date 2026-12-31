package edu.lyra.members.api.config.cache;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Stream;

import jakarta.persistence.Entity;
import jakarta.persistence.Transient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.util.ClassUtils;

import static org.assertj.core.api.Assertions.assertThat;

class CacheShapeTest {

    /**
     * Versions that are live together read each other's cache entries, which hold the fields of an entity by position.
     * So a change of those fields needs another name for the cache.
     */
    @Test
    void namesTheCacheByTheFieldsOfTheEntities()
            throws NoSuchAlgorithmException, IOException {
        final var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Entity.class));
        final List<String> fields = scanner.findCandidateComponents("edu.lyra.members.api").stream()
                                           .map(BeanDefinition::getBeanClassName)
                                           .flatMap(CacheShapeTest::fieldsOf)
                                           .sorted()
                                           .toList();

        final byte[] hash = MessageDigest.getInstance("SHA-256")
                                         .digest(String.join("\n", fields).getBytes(StandardCharsets.UTF_8));

        final String prefix = PropertiesLoaderUtils.loadProperties(new ClassPathResource("application.properties"))
                                                   .getProperty("spring.jpa.properties.hibernate.cache.region_prefix");
        assertThat(fields).isNotEmpty();
        assertThat(prefix).as("set the middle of region_prefix to %s: the entities changed", shape(hash))
                          .startsWith("members-" + shape(hash) + "-")
                          // Filled in by the build.
                          .doesNotContain("@");
    }

    private static String shape(final byte[] hash) {
        return HexFormat.of().formatHex(hash, 0, 4);
    }

    private static Stream<String> fieldsOf(final String entity) {
        return Stream.<Class<?>>iterate(ClassUtils.resolveClassName(entity, null),
                                        type -> type != Object.class,
                                        Class::getSuperclass)
                     .flatMap(type -> Stream.of(type.getDeclaredFields()))
                     .filter(CacheShapeTest::isStored)
                     .map(field -> entity + '.' + field.getName() + ':' + field.getGenericType().getTypeName());
    }

    private static boolean isStored(final Field field) {
        return ! Modifier.isStatic(field.getModifiers()) && ! Modifier.isTransient(field.getModifiers()) &&
               ! field.isSynthetic() && ! field.isAnnotationPresent(Transient.class) &&
               ! field.getName().startsWith("$$");
    }

}
