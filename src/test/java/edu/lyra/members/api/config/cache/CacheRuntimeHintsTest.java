package edu.lyra.members.api.config.cache;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.TypeReference;

import static org.assertj.core.api.Assertions.assertThat;

class CacheRuntimeHintsTest {

    private final RuntimeHints hints = new RuntimeHints();

    CacheRuntimeHintsTest() {
        new CacheRuntimeHints().registerHints(this.hints, this.getClass().getClassLoader());
    }

    @Test
    void letsTheNativeImageSerializeEveryCachedType() {
        assertThat(CacheRuntimeHints.CACHED_TYPES).isNotEmpty().allSatisfy(
                name -> assertThat(this.hints.reflection().getTypeHint(TypeReference.of(this.typeOf(name))))
                        .as(name).isNotNull()
                        .satisfies(hint -> assertThat(hint.hasJavaSerialization()).isTrue()));
        assertThat(this.hints.reflection().getTypeHint(UUID.class).hasJavaSerialization()).isTrue();
    }

    @Test
    void letsHibernateMakeTheRegionFactoryByItsName() {
        assertThat(this.hints.reflection().getTypeHint(ValkeyRegionFactory.class).getMemberCategories())
                .contains(MemberCategory.INVOKE_DECLARED_CONSTRUCTORS);
    }

    private Class<?> typeOf(final String name) {
        try {
            return Class.forName(name, false, this.getClass().getClassLoader());
        } catch(final ClassNotFoundException missing) {
            throw new AssertionError("The cache is allowed a type that is not there: " + name, missing);
        }
    }

}
