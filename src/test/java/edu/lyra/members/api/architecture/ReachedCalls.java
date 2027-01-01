package edu.lyra.members.api.architecture;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaCodeUnit;
import lombok.experimental.UtilityClass;
import org.springframework.web.bind.annotation.RequestMapping;

/** What a piece of code ends up calling, whichever class of the application makes the call for it. */
@UtilityClass
class ReachedCalls {

    /**
     * Every call and method reference made from the given code, directly or through the application's own classes and
     * the implementations of its interfaces. The domain is not entered: a call into it is what the rules look at.
     */
    static Stream<JavaAccess<?>> from(final Collection<? extends JavaCodeUnit> start) {
        final Deque<JavaCodeUnit>           pending = new ArrayDeque<>(start);
        final Set<JavaCodeUnit>             seen    = new HashSet<>();
        final Stream.Builder<JavaAccess<?>> reached = Stream.builder();
        while(! pending.isEmpty()) {
            final JavaCodeUnit unit = pending.pop();
            if(seen.add(unit)) {
                Stream.concat(unit.getMethodCallsFromSelf().stream(), unit.getMethodReferencesFromSelf().stream())
                      .forEach(access -> {
                          reached.add(access);
                          implementations(access.getTargetOwner(), access.getName()).forEach(pending::push);
                      });
            }
        }
        return reached.build();
    }

    private static Stream<JavaCodeUnit> implementations(final JavaClass owner, final String name) {
        // Every class is a subclass of Object: only what the application declares is followed to its implementations.
        if(! owner.getPackageName().startsWith("edu.lyra.members.api")) {
            return Stream.empty();
        }
        return Stream.concat(Stream.of(owner), owner.getAllSubclasses().stream())
                     .filter(type -> ! type.getPackageName().contains(".domain"))
                     .flatMap(type -> type.getCodeUnits().stream())
                     .filter(unit -> unit.getName().equals(name))
                     // A handler is only ever called by Spring: methodOn(...) records the call to write a link.
                     .filter(unit -> ! unit.isMetaAnnotatedWith(RequestMapping.class));
    }

}
