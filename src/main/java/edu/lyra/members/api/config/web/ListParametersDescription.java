package edu.lyra.members.api.config.web;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.parameters.Parameter;
import org.jspecify.annotations.NonNull;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.web.method.HandlerMethod;

/**
 * Describes the query parameters of each list with what its {@link ListParameters} accept: springdoc describes Spring
 * Data's, the same for all of them.
 *
 * @author Esteban Cristóbal Rodríguez
 */
class ListParametersDescription
        implements OperationCustomizer {

    private static final String SORT = "Some of %s, each once at most, and then asc (the default) or desc, which " +
                                       "all of them take. Give the parameter once.";

    @Override
    public @NonNull Operation customize(final @NonNull Operation operation, final @NonNull HandlerMethod method) {
        ListParameters.of(method).ifPresent(
                accepted -> Stream.ofNullable(operation.getParameters()).flatMap(List::stream)
                                  .forEach(parameter -> describe(parameter, accepted)));
        return operation;
    }

    private static void describe(final Parameter parameter, final ListParameters accepted) {
        switch(parameter.getName()) {
            case ListParameters.PAGE ->
                    parameter.getSchema().setMaximum(BigDecimal.valueOf(ListParameters.MAX_PAGE));
            case ListParameters.SIZE ->
                    parameter.getSchema().setMaximum(BigDecimal.valueOf(ListParameters.MAX_SIZE));
            case ListParameters.SORT -> {
                parameter.setDescription(SORT.formatted(String.join(", ", accepted.sortFields())));
                parameter.getSchema().setMaxItems(1);
                parameter.getSchema().getItems().setPattern(accepted.publishedSortPattern());
            }
            default -> {
                // Any other parameter is the operation's own.
            }
        }
    }

}
