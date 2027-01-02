package edu.lyra.members.api.architecture;

import java.util.List;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.properties.CanBeAnnotated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.annotatedWith;

/** Which methods Spring MVC serves, for the rules that hold them to something. */
final class Mappings {

    /** The methods mapped to one HTTP method. */
    static final DescribedPredicate<CanBeAnnotated> IS_HTTP_MAPPED =
            annotatedWith(GetMapping.class).or(annotatedWith(PostMapping.class)).or(annotatedWith(PutMapping.class))
                                           .or(annotatedWith(PatchMapping.class))
                                           .or(annotatedWith(DeleteMapping.class));

    private Mappings() {}

    // Mapped to one HTTP method, or by a plain @RequestMapping.
    static DescribedPredicate<JavaMethod> requestMapped(final String description) {
        return DescribedPredicate.describe(description, method -> List
                .of(RequestMapping.class, GetMapping.class, PostMapping.class, PutMapping.class, PatchMapping.class,
                    DeleteMapping.class)
                .stream().anyMatch(method::isAnnotatedWith));
    }

}
