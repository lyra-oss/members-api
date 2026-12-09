package edu.lyra.members.api.postman;

import java.util.ArrayList;
import java.util.List;

import tools.jackson.databind.JsonNode;

/**
 * The description of the collection: how to try it, who calls the API and the catalog of scopes.
 *
 * @author Esteban Cristóbal Rodríguez
 */
final class PostmanOverview {

    private PostmanOverview() {
    }

    static String of(final JsonNode spec) {
        final JsonNode scopes = spec.path("components").path("securitySchemes").path("oauth2").path("flows")
                                    .path("password").path("scopes");
        final List<String> catalog = new ArrayList<>();
        scopes.properties().forEach(scope -> catalog.add("- `" + scope.getKey() + "` - " + scope.getValue().asString()));
        //@formatter:off
        return """
                %s.

                ## Try it

                1. Pick the **local** environment and set the identity-provider variables (`tokenUrl`, `clientId`, and each
                   persona's `...Username` / `...Password`). Tokens are fetched automatically before every request.
                2. Run a folder under **Scenarios** (right-click, *Run folder*): each is a complete, self-checking story through the
                   API, creating its own data and cleaning up after itself.
                3. Browse **Endpoints** for the full reference of every operation, with its required scope, request body and every
                   documented response.

                ## Who calls it

                Every request carries a bearer token for one of three personas: **admin** (can do everything), **parent** and
                **teacher** (self-registration and their own records). Required scopes per operation are listed on each request;
                the full catalog is:

                %s

                ## Errors

                Failures are RFC 9457 problem details (`application/problem+json`) with a `title`, a `status` and, for
                validation errors, an `errors` array naming each offending property.""".formatted(
                spec.path("info").path("description").asString(), String.join("\n", catalog));
        //@formatter:on
    }

}
