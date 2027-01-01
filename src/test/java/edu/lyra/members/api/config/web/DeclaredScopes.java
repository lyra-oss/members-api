package edu.lyra.members.api.config.web;

import java.util.Arrays;
import java.util.List;

import io.swagger.v3.oas.annotations.security.OAuthScope;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import lombok.experimental.UtilityClass;

/** The scopes that the OpenAPI security scheme declares, for tests outside this package. */
@UtilityClass
public class DeclaredScopes {

    public static List<String> names() {
        return Arrays.stream(OpenApiSecurityConfiguration.class.getAnnotation(SecurityScheme.class).flows().password()
                                                               .scopes()).map(OAuthScope::name).toList();
    }

}
