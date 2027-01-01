package edu.lyra.members.api.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import lombok.experimental.UtilityClass;
import org.springframework.transaction.annotation.Transactional;

/** What the rules take for a use case that writes. */
@UtilityClass
class Transactions {

    /**
     * Whether the method runs in a transaction that may write: its own one, or else that of its class, which only a
     * public method gets.
     */
    static boolean writes(final JavaMethod method) {
        if(method.isAnnotatedWith(Transactional.class)) {
            return ! method.getAnnotationOfType(Transactional.class).readOnly();
        }
        return method.getModifiers().contains(JavaModifier.PUBLIC) && writesByDefault(method.getOwner());
    }

    static boolean writesByDefault(final JavaClass service) {
        return service.isAnnotatedWith(Transactional.class) &&
               ! service.getAnnotationOfType(Transactional.class).readOnly();
    }

}
