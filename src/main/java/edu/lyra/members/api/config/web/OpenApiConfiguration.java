package edu.lyra.members.api.config.web;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.OAuthFlow;
import io.swagger.v3.oas.annotations.security.OAuthFlows;
import io.swagger.v3.oas.annotations.security.OAuthScope;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.ResolvableType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.method.HandlerMethod;

/**
 * The OpenAPI description springdoc serves at {@code /v3/api-docs}, generated from the controllers and their Bean
 * Validation-annotated request records - the single source of truth the committed Postman collection and the generated
 * k6 client are both generated from, so the API is never defined twice.
 *
 * <p>The {@code oauth2} {@link SecurityScheme} declared here is what every controller method's
 * {@code @SecurityRequirement(name = "oauth2", ...)} refers to by name; springdoc resolves the two together when
 * rendering each operation's security section, so this is the one place the full scope catalog - which scope means what
 * - needs to be kept in sync with {@code keycloak/lyra-realm.json}'s {@code clientScopes} (that file isn't shipped with
 * the application artifact, so nothing re-derives this list from it automatically).
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Configuration
//@formatter:off
@SecurityScheme(
        name = "oauth2",
        type = SecuritySchemeType.OAUTH2,
        flows = @OAuthFlows(
                password = @OAuthFlow(
                        // Illustrative only: the real Keycloak host and realm are environment-specific and supplied
                        // at deploy time (spring.security.oauth2.resourceserver.jwt.issuer-uri has no built-in
                        // default - see SpringSecurityConfiguration); springdoc still requires some syntactically
                        // valid URL here to render the scheme.
                        tokenUrl = "https://placeholder.invalid/realms/lyra/protocol/openid-connect/token",
                        scopes = {
                                @OAuthScope(
                                        name = "classrooms.create",
                                        description = "Permission to create classrooms"),
                                @OAuthScope(
                                        name = "classrooms.delete",
                                        description = "Permission to delete classrooms"),
                                @OAuthScope(
                                        name = "classrooms.read",
                                        description = "Permission to look up classroom records"),
                                @OAuthScope(
                                        name = "classrooms.update",
                                        description = "Permission to update classroom records"),
                                @OAuthScope(
                                        name = "kids.create",
                                        description = "Permission to register kids"),
                                @OAuthScope(
                                        name = "kids.delete",
                                        description = "Permission to delete kid records"),
                                @OAuthScope(
                                        name = "kids.read",
                                        description = "Permission to look up kid records"),
                                @OAuthScope(
                                        name = "kids.update",
                                        description = "Permission to update kid records"),
                                @OAuthScope(
                                        name = "parents.create",
                                        description = "Permission to create parent accounts"),
                                @OAuthScope(
                                        name = "parents.delete",
                                        description = "Permission to delete parent accounts"),
                                @OAuthScope(
                                        name = "parents.read",
                                        description = "Permission to look up parent records"),
                                @OAuthScope(
                                        name = "parents.update",
                                        description = "Permission to update parent accounts"),
                                @OAuthScope(
                                        name = "persons.read",
                                        description = "Permission to look up person records"),
                                @OAuthScope(
                                        name = "schools.create",
                                        description = "Permission to create schools"),
                                @OAuthScope(
                                        name = "schools.delete",
                                        description = "Permission to delete schools"),
                                @OAuthScope(
                                        name = "schools.read",
                                        description = "Permission to look up school records"),
                                @OAuthScope(
                                        name = "schools.update",
                                        description = "Permission to update school records"),
                                @OAuthScope(
                                        name = "teachers.create",
                                        description = "Permission to register teachers"),
                                @OAuthScope(
                                        name = "teachers.delete",
                                        description = "Permission to delete teacher accounts"),
                                @OAuthScope(
                                        name = "teachers.read",
                                        description = "Permission to look up teacher records"),
                                @OAuthScope(
                                        name = "teachers.update",
                                        description = "Permission to update teacher records"),
                                // Not a real Keycloak client scope - see SecurityRequirementAuthorizationManager's
                                // ROLE_SCOPE_PREFIX ("role:") handling, which reads this as a realm-role requirement
                                // instead. OpenAPI's security model has no vocabulary of its own for "the caller's
                                // realm role", so it rides inside the same scopes array as every real scope.
                                @OAuthScope(
                                        name = "role:admin",
                                        description =
                                                "Marker: requires the realm role 'admin', not a real OAuth2 scope")
                        }
                )
        )
)
//@formatter:on
class OpenApiConfiguration {

    @Bean
    OpenAPI membersApiOpenApi() {
        //@formatter:off
        return new OpenAPI().info(new Info().title("Lyra Members API")
                                             .description("Service to manage Lyra users")
                                             .version("v0"))
                             .tags(TAGS.values().stream().toList());
        //@formatter:on
    }

    /**
     * Several controllers declare a method of the same name (every {@code *Controller} has its own {@code findAll},
     * {@code get}, {@code create}, ...), so springdoc's default operationId (the bare method name) collides across
     * them; it disambiguates by appending {@code _1}, {@code _2}, etc. in whatever order it happens to visit the
     * controllers, which is not guaranteed to stay stable as controllers are added or reordered. Prefixing with the
     * declaring controller's name (e.g. {@code schoolFindAll}, {@code kidGet}) makes every operationId unique and
     * stable by construction instead - both the committed Postman collection and the generated k6 client name their
     * requests/methods after it.
     *
     * @return a customizer that rewrites every operation's id to {@code <controller><Method>}
     */
    @Bean
    OperationCustomizer uniqueOperationIds() {
        return this::withUniqueOperationId;
    }

    private Operation withUniqueOperationId(final Operation operation, final HandlerMethod handlerMethod) {
        // Every @RestController is guaranteed to have a simple name ending in "Controller" - see
        // NamingRulesTest.controllersAreNamedController - so this can strip the suffix unconditionally.
        final String controllerName = handlerMethod.getBeanType().getSimpleName();
        final String entity = controllerName.substring(0, controllerName.length() - "Controller".length());
        final String methodName = handlerMethod.getMethod().getName();
        //@formatter:off
        operation.setOperationId(Character.toLowerCase(entity.charAt(0)) + entity.substring(1) +
                Character.toUpperCase(methodName.charAt(0)) + methodName.substring(1));
        //@formatter:on
        return operation;
    }

    /**
     * The responses every operation shares are derived from how it is declared, instead of repeating them on every
     * controller method: {@code 201 Created} (with its {@code Location} header) for a {@code POST}, {@code 204 No
     * Content} for any other method returning a bodiless {@link ResponseEntity}, {@code 401}/{@code 403} for every
     * secured operation, {@code 400} for every operation taking a request body, and {@code 404} for every
     * {@link ResponseEntity} that is {@code 404} when its resource is missing. Only the responses specific to one
     * operation (a {@code 409} conflict, say) are declared on its controller method.
     *
     * @return a customizer that completes every operation's responses
     */
    @Bean
    OperationCustomizer standardResponses() {
        return this::withStandardResponses;
    }

    private Operation withStandardResponses(final Operation operation, final HandlerMethod handlerMethod) {
        final ResolvableType returnType = ResolvableType.forMethodReturnType(handlerMethod.getMethod());
        final boolean        entity     = ResponseEntity.class.equals(returnType.resolve());
        final boolean        post       = handlerMethod.hasMethodAnnotation(PostMapping.class);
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
            responses.addApiResponse("400", this.problem("The request is invalid, or it refers to a resource that " +
                                                           "does not exist", VALIDATION_EXAMPLE));
        }
        if(operation.getSecurity() != null && ! operation.getSecurity().isEmpty()) {
            responses.addApiResponse("401", new ApiResponse().description("The access token is missing or invalid"));
            responses.addApiResponse("403", new ApiResponse().description(
                    "The token lacks a required scope, or the caller is not allowed to act on this resource"));
        }
        this.describeProblems(responses);
        operation.setTags(List.of(this.tagOf(handlerMethod).getName()));
        operation.setResponses(this.sortedByStatus(responses));
        this.describePathParameters(operation);
        return operation;
    }

    /**
     * Groups every operation under the resource its controller serves, named after the controller
     * ({@code <Resource>Controller} or {@code <Resource>AssociationsController}) - so a controller serving a
     * sub-resource, like {@code /schools/{schoolId}/classrooms}, is listed with the classrooms it returns rather than
     * the schools it is nested under, wherever that controller's package is.
     */
    private Tag tagOf(final HandlerMethod handlerMethod) {
        final String controller = handlerMethod.getBeanType().getSimpleName();
        final String resource   = controller.replaceFirst("(Associations)?Controller$", "");
        return TAGS.get(resource.toLowerCase(Locale.ROOT));
    }

    /**
     * A {@code @ApiResponse} declared on a controller method without its own content inherits the method's success
     * body type, which would document a conflict as returning, say, a classroom. Every {@code 409} and {@code 422}
     * this API returns is a problem-details body instead, so that content is set here.
     */
    private void describeProblems(final ApiResponses responses) {
        final ApiResponse conflict = responses.get("409");
        if(conflict != null) {
            conflict.setContent(this.problem(conflict.getDescription(),
                                             problemExample(CONFLICT, "Conflict")).getContent());
        }
        final ApiResponse unprocessable = responses.get("422");
        if(unprocessable != null) {
            unprocessable.setContent(this.problem(unprocessable.getDescription(),
                                                  problemExample(UNPROCESSABLE, "Unprocessable Content")).getContent());
        }
    }

    private void asCreated(final ApiResponses responses) {
        final ApiResponse ok = responses.remove("200");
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

    private ApiResponse problem(final String description, final Example example) {
        //@formatter:off
        final MediaType media = new MediaType().schema(new Schema<>().$ref("#/components/schemas/Problem"))
                                               .addExamples("problem", example);
        return new ApiResponse().description(description)
                                .content(new Content().addMediaType("application/problem+json", media));
        //@formatter:on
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

    /**
     * Adds the {@code Problem} schema every error response above refers to: the RFC 9457 problem details
     * {@link ProblemDetailsControllerAdvice} writes, plus the {@code timestamp} and {@code errors} it always adds.
     *
     * @return a customizer that registers the {@code Problem} schema
     */
    @Bean
    OpenApiCustomizer problemSchema() {
        final ArraySchema errors = new ArraySchema();
        errors.setDescription("Per-field validation errors or conflict codes");
        errors.setItems(new ObjectSchema().additionalProperties(new StringSchema()));
        //@formatter:off
        return openApi -> openApi.getComponents().addSchemas("Problem", new ObjectSchema()
                .description("RFC 9457 problem details describing why a request failed")
                .addProperty("type", new StringSchema().format("uri").example(
                        "https://lyra.sagittec.com/problems/validation-error"))
                .addProperty(TITLE, new StringSchema().example("Validation failed"))
                .addProperty(STATUS, new Schema<Integer>().type("integer").example(BAD_REQUEST))
                .addProperty("detail", new StringSchema().description("Human-readable explanation, when there is one"))
                .addProperty(TIMESTAMP, new StringSchema().format("date-time"))
                .addProperty("errors", errors));
        //@formatter:on
    }

    private static final String TITLE     = "title";
    private static final String STATUS    = "status";
    private static final String TIMESTAMP = "timestamp";
    private static final int BAD_REQUEST  = 400;
    private static final int CONFLICT     = 409;
    private static final int UNPROCESSABLE = 422;

    private static final Map<String, Tag> TAGS = tags();

    private static Map<String, Tag> tags() {
        final Map<String, Tag> tags = new LinkedHashMap<>();
        tags.put("root", new Tag().name("Root").description("Entry point listing links to every collection"));
        tags.put("school", new Tag().name("Schools").description("Schools that group classrooms and teachers"));
        tags.put("teacher", new Tag().name("Teachers").description("Teachers, each belonging to one school"));
        tags.put("parent", new Tag().name("Parents").description("Parents, linked to the kids they look after"));
        tags.put("kid", new Tag().name("Kids").description(
                "Kids, linked to a parent and enrolled in a classroom; a caller only sees the kids their role allows"));
        tags.put("classroom", new Tag().name("Classrooms").description(
                "Classrooms of a school, with their teachers, tutor and enrolled kids"));
        tags.put("person", new Tag().name("Persons").description(
                "People known to the system, and the parent and teacher roles an admin can grant or revoke"));
        return tags;
    }

    private static final Example VALIDATION_EXAMPLE = new Example().value(validationExample());

    // Ordered maps (not Map.of, whose iteration order changes from one JVM run to the next): the exported description
    // has to be byte-identical on every run for the committed Postman collection to be regenerable and checkable.
    private static Example problemExample(final int status, final String title) {
        final Map<String, Object> problem = new LinkedHashMap<>();
        problem.put("type", "about:blank");
        problem.put(TITLE, title);
        problem.put(STATUS, status);
        problem.put("detail", "A human-readable explanation of what went wrong");
        problem.put(TIMESTAMP, "2026-01-15T10:30:00Z");
        return new Example().value(problem);
    }

    private static Map<String, Object> validationExample() {
        final Map<String, String> error = new LinkedHashMap<>();
        error.put("entity", "schoolRequest");
        error.put("property", "name");
        error.put("message", "must not be blank");
        final Map<String, Object> problem = new LinkedHashMap<>();
        problem.put("type", "https://lyra.sagittec.com/problems/validation-error");
        problem.put(TITLE, "Validation failed");
        problem.put(STATUS, BAD_REQUEST);
        problem.put(TIMESTAMP, "2026-01-15T10:30:00Z");
        problem.put("errors", List.of(error));
        return problem;
    }

    private static final Map<String, String> PATH_PARAMETER_EXAMPLES = Map.of(
            "schoolId", ApiExamples.SCHOOL_ID,
            "teacherId", ApiExamples.TEACHER_ID,
            "parentId", ApiExamples.PARENT_ID,
            "kidId", ApiExamples.KID_ID,
            "classroomId", ApiExamples.CLASSROOM_ID);

}
