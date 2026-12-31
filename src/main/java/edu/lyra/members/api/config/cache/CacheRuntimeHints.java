package edu.lyra.members.api.config.cache;

import java.io.Serializable;
import java.util.Set;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.util.ClassUtils;

/**
 * What the native image needs for the cache: Hibernate makes the region factory by its name, and the entries are
 * written with Java serialization. Redisson ships the hints for itself.
 */
class CacheRuntimeHints
        implements RuntimeHintsRegistrar {

    /**
     * Every class that the cache holds, keys and values, as Java serialization names them. Nothing else is read back
     * from Valkey, so whoever can write there cannot make the application build an object of their choice. A type that
     * is missing fails CachedRequestsTest.
     */
    static final Set<String> CACHED_TYPES = Set.of(
            "[Ljava.io.Serializable;",
            "[Ljava.lang.Object;",
            "[Ljava.lang.String;",
            "java.lang.Boolean",
            "java.lang.Integer",
            "java.lang.Long",
            "java.lang.Number",
            "java.time.Ser",
            "java.util.ArrayList",
            "java.util.UUID",
            "org.hibernate.cache.internal.BasicCacheKeyImplementation",
            "org.hibernate.cache.internal.QueryResultsCacheImpl$CacheItem",
            "org.hibernate.cache.spi.QueryKey",
            "org.hibernate.cache.spi.entry.CollectionCacheEntry",
            "org.hibernate.cache.spi.entry.StandardCacheEntryImpl",
            "org.hibernate.cache.spi.support.AbstractReadWriteAccess$Item",
            "org.hibernate.cache.spi.support.AbstractReadWriteAccess$SoftLockImpl",
            "org.hibernate.query.internal.QueryParameterBindingsImpl$ParameterBindingsMementoImpl"
    );

    /**
     * What is written without its own name in the stream (a date goes as java.time.Ser, a string as text), so it is not
     * in the list above. Java serialization still looks into each class, which a native image only allows when told.
     */
    private static final Set<String> WRITTEN_UNDER_ANOTHER_NAME = Set.of(
            "java.lang.String",
            "java.time.LocalDate",
            "java.time.LocalDateTime"
    );

    @Override
    public void registerHints(final RuntimeHints hints, final @Nullable ClassLoader classLoader) {
        hints.reflection().registerType(ValkeyRegionFactory.class, MemberCategory.INVOKE_DECLARED_CONSTRUCTORS);
        Stream.concat(CACHED_TYPES.stream(), WRITTEN_UNDER_ANOTHER_NAME.stream())
                .map(name -> ClassUtils.resolveClassName(name, classLoader).asSubclass(Serializable.class))
                .forEach(hints.reflection()::registerJavaSerialization);
    }

}
