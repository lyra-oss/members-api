package edu.lyra.members.api.config.web;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.core.ResolvableType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.method.HandlerMethod;

import static org.springframework.hateoas.MediaTypes.HAL_JSON_VALUE;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

/**
 * The responses every operation shares are derived from how it is declared, instead of repeating them on every
 * controller method: {@code 201 Created} (with its {@code Location} header) for a {@code POST}, {@code 204 No
 * Content} for any other method returning a bodiless {@link ResponseEntity}, which changes a resource and so can also
 * end in a {@code 409} when another request changes it at the same time, {@code 401}/{@code 403} for every secured
 * operation, {@code 400} for every operation, since each refuses a query parameter that it does not take, and
 * {@code 404} for every {@link ResponseEntity} that is {@code 404} when its resource is missing. Only the responses
 * specific to one operation (a {@code 409} for another reason, say) are declared on its controller method.
 *
 * @author Esteban Cristóbal Rodríguez
 */
class StandardResponses
        implements OperationCustomizer {

    private static final Map<String, String> PATH_PARAMETER_EXAMPLES = Map.of(
            "schoolId", ApiExamples.SCHOOL_ID,
            "teacherId", ApiExamples.TEACHER_ID,
            "parentId", ApiExamples.PARENT_ID,
            "kidId", ApiExamples.KID_ID,
            "classroomId", ApiExamples.CLASSROOM_ID);

    @Override
    public @NonNull Operation customize(final @NonNull Operation operation, final @NonNull HandlerMethod method) {
        final ResolvableType returnType = ResolvableType.forMethodReturnType(method.getMethod());
        final boolean        entity     = ResponseEntity.class.equals(returnType.resolve());
        final boolean        post       = method.hasMethodAnnotation(PostMapping.class);
        final ApiResponses   responses  = operation.getResponses();
        if(entity && post) {
            this.asCreated(responses);
        } else if(entity && Void.class.equals(returnType.getGeneric(0).resolve())) {
            responses.remove("200");
            responses.addApiResponse("204", new ApiResponse().description("No Content"));
            responses.addApiResponse("409", this.withConcurrentChange(responses.get("409")));
        }
        if(entity && ! post) {
            responses.addApiResponse("404", new ApiResponse().description("No resource exists with the given id"));
        }
        if(operation.getRequestBody() != null) {
            responses.addApiResponse("400", OpenApiProblems.problem(
                    "The request is invalid", OpenApiProblems.VALIDATION_EXAMPLE));
        } else {
            // Also without parameters of its own: a request is refused for one that it does not take.
            responses.addApiResponse("400", OpenApiProblems.problem("A parameter of the request is invalid",
                                                                    OpenApiProblems.PARAMETER_EXAMPLE));
        }
        if(ListParameters.of(method).isPresent()) {
            responses.addApiResponse("414", new ApiResponse().description("The parameters make the URI too long"));
        }
        if(operation.getSecurity() != null && ! operation.getSecurity().isEmpty()) {
            responses.addApiResponse("401", new ApiResponse().description("The access token is missing or invalid"));
            responses.addApiResponse("403", new ApiResponse().description(
                    "The token lacks a required scope, or the caller is not allowed to act on this resource"));
        }
        OpenApiProblems.describe(responses);
        responses.values().forEach(this::asHalToo);
        operation.setTags(List.of(OpenApiTags.of(method).getName()));
        operation.setResponses(this.sortedByStatus(responses));
        this.describePathParameters(operation);
        return operation;
    }

    private void asCreated(final ApiResponses responses) {
        final ApiResponse ok      = responses.remove("200");
        final ApiResponse created = new ApiResponse().description("Created");
        if(ok != null) {
            created.content(ok.getContent());
        }
        created.addHeaderObject("Location", new Header().description("URI of the created resource")
                                                        .schema(new StringSchema().format("uri")));
        responses.addApiResponse("201", created);
    }

    private ApiResponse withConcurrentChange(final @Nullable ApiResponse conflict) {
        return new ApiResponse().description(
                conflict == null ? "Another request changed the same data at the same time; try again" :
                conflict.getDescription() + ", or another request changed the same data at the same time");
    }

    // A client that does not ask for plain JSON gets the same body with the type of its links.
    private void asHalToo(final ApiResponse response) {
        final MediaType json = Optional.ofNullable(response.getContent()).map(content -> content.get(
                APPLICATION_JSON_VALUE)).orElse(null);
        if(json != null) {
            response.getContent().addMediaType(HAL_JSON_VALUE, json);
        }
    }

    private ApiResponses sortedByStatus(final ApiResponses responses) {
        final ApiResponses sorted = new ApiResponses();
        new TreeMap<>(responses).forEach(sorted::addApiResponse);
        return sorted;
    }

    private void describePathParameters(final Operation operation) {
        if(operation.getParameters() == null) {
            return;
        }
        for(final Parameter parameter : operation.getParameters()) {
            final String example = PATH_PARAMETER_EXAMPLES.get(parameter.getName());
            if("path".equals(parameter.getIn()) && example != null) {
                parameter.setExample(example);
            }
        }
    }

}
