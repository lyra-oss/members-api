package edu.lyra.members.api.config.web;

import io.swagger.v3.oas.models.Operation;
import org.jspecify.annotations.NonNull;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.web.method.HandlerMethod;

/**
 * Several controllers declare a method of the same name (every {@code *Controller} has its own {@code findAll},
 * {@code get}, {@code create}, ...), so springdoc's default operationId (the bare method name) collides across
 * them; it disambiguates by appending {@code _1}, {@code _2}, etc. in whatever order it happens to visit the
 * controllers, which is not guaranteed to stay stable as controllers are added or reordered. Prefixing with the
 * declaring controller's name (e.g. {@code schoolFindAll}, {@code kidGet}) makes every operationId unique and
 * stable by construction instead - both the committed Postman collection and the generated k6 client name their
 * requests/methods after it.
 *
 * @author Esteban Cristóbal Rodríguez
 */
class OperationIds
        implements OperationCustomizer {

    @Override
    public @NonNull Operation customize(final @NonNull Operation operation, final @NonNull HandlerMethod method) {
        // Every @RestController is guaranteed to have a simple name ending in "Controller" - see
        // NamingRulesTest.controllersAreNamedController - so this can strip the suffix unconditionally.
        final String controllerName = method.getBeanType().getSimpleName();
        final String entity         = controllerName.substring(0, controllerName.length() - "Controller".length());
        final String methodName     = method.getMethod().getName();
        //@formatter:off
        operation.setOperationId(Character.toLowerCase(entity.charAt(0)) + entity.substring(1) +
                Character.toUpperCase(methodName.charAt(0)) + methodName.substring(1));
        //@formatter:on
        return operation;
    }

}
