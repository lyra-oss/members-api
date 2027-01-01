package edu.lyra.members.api.config.web;

import java.lang.reflect.Method;
import java.util.UUID;

import lombok.experimental.UtilityClass;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.method.HandlerMethod;

/**
 * Builds the {@link HandlerMethod}s the OpenAPI customizers are given, from a fixture named like a real controller.
 */
@UtilityClass
class OpenApiHandlers {

    static HandlerMethod of(final String methodName) {
        for(final Method method : SchoolController.class.getDeclaredMethods()) {
            if(method.getName().equals(methodName)) {
                return new HandlerMethod(new SchoolController(), method);
            }
        }
        throw new IllegalArgumentException(methodName);
    }

    static class SchoolController {

        @PostMapping
        ResponseEntity<String> create() {
            return ResponseEntity.ok("created");
        }

        ResponseEntity<Void> remove() {
            return ResponseEntity.ok().build();
        }

        ResponseEntity<String> get() {
            return ResponseEntity.ok("school");
        }

        String plain() {
            return "plain";
        }

        PagedModel<ListedModel> page() {
            return PagedModel.empty();
        }

        ResponseEntity<PagedModel<ListedModel>> pageOfOne() {
            return ResponseEntity.ok(PagedModel.empty());
        }

    }

    record ListedModel(UUID id, String name) {}

}
