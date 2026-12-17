package edu.lyra.members.api.config.web;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

import edu.lyra.members.api.AccessModel;
import io.swagger.v3.oas.annotations.security.OAuthScope;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OpenApiScopeCatalogTest {

    @Test
    void documentsExactlyThePermissionsTheIdentityProviderGrants() {
        final SecurityScheme scheme = OpenApiSecurityConfiguration.class.getAnnotation(SecurityScheme.class);
        final Map<String, String> documented = Arrays.stream(scheme.flows().password().scopes()).collect(
                Collectors.toMap(OAuthScope::name, OAuthScope::description));
        assertEquals(AccessModel.load().permissions(), documented);
    }

}
