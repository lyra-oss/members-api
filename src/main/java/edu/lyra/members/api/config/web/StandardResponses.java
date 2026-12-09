package edu.lyra.members.api.config.web;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.jspecify.annotations.NonNull;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.core.ResolvableType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.method.HandlerMethod;

/**
 * The responses every operation shares are derived from how it is declared, instead of repeating them on every
 * controller method: {@code 201 Created} (with its {@code Location} header) for a {@code POST}, {@code 204 No
 * Content} for any other method returning a bodiless {@link ResponseEntity}, {@code 401}/{@code 403} for every
 * secured operation, {@code 400} for every operation taking a request body, and {@code 404} for every
 * {@link ResponseEntity} that is {@code 404} when its resource is missing. Only the responses specific to one
 * operation (a {@code 409} conflict, say) are declared on its controller method.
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
        }
        if(entity && ! post) {
            responses.addApiResponse("404", new ApiResponse().description("No resource exists with the given id"));
        }
        if(operation.getRequestBody() != null) {
            responses.addApiResponse("400", OpenApiProblems.problem(
                    "The request is invalid, or it refers to a resource that does not exist",
                    OpenApiProblems.VALIDATION_EXAMPLE));
        }
        if(operation.getSecurity() != null && ! operation.getSecurity().isEmpty()) {
            responses.addApiResponse("401", new ApiResponse().description("The access token is missing or invalid"));
            responses.addApiResponse("403", new ApiResponse().description(
                    "The token lacks a required scope, or the caller is not allowed to act on this resource"));
        }
        OpenApiProblems.describe(responses);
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
