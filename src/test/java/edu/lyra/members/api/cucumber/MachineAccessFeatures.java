package edu.lyra.members.api.cucumber;

import java.util.Arrays;
import java.util.Map;

import edu.lyra.members.api.AccessModel;
import edu.lyra.members.api.config.security.Permission;
import edu.lyra.members.api.config.security.TokenClaims;
import io.cucumber.java.en.When;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** Calls the API with the token of an application: it names its client, and no person. */
public class MachineAccessFeatures
        extends AbstractResourceFeatures {

    // Valid for every write of the scenarios, so that what refuses them is who asks.
    private static final Map<String, Object> BODIES = Map.of(
            "/schools", Map.of("name", "Another school"),
            "/parents", Map.of("name", "Pablo", "surname", "Garcia", "mail", "pablo@example.com"),
            "/teachers", Map.of("name", "Pablo", "surname", "Garcia", "mail", "pablo@example.com"),
            "/teachers/{teacher}", Map.of("surname", "Garcia"));

    private static RequestPostProcessor application(final GrantedAuthority... authorities) {
        return jwt().jwt(token -> token.claim(TokenClaims.CLIENT_ID, "a-consumer")).authorities(authorities);
    }

    @When("an application holding a consumer's permissions asks for {string}")
    public void anApplicationAsksFor(final String path)
            throws Exception {
        this.scenarioContext.setJwtProcessor(application(AccessModel.load().consumerPermissions().stream()
                .map(permission -> new SimpleGrantedAuthority("SCOPE_" + permission))
                .toArray(GrantedAuthority[]::new)));
        this.perform(request(HttpMethod.GET, this.resolve(path)));
    }

    @When("an application holding every permission sends {word} {string}")
    public void anApplicationSends(final String method, final String path)
            throws Exception {
        final GrantedAuthority[] everything = Arrays.stream(Permission.values()).map(Permission::authority)
                .map(SimpleGrantedAuthority::new).toArray(GrantedAuthority[]::new);
        final GrantedAuthority[] andAdmin = Arrays.copyOf(everything, everything.length + 1);
        andAdmin[everything.length] = new SimpleGrantedAuthority("ROLE_admin");
        this.scenarioContext.setJwtProcessor(application(andAdmin));
        final Object body = "DELETE".equals(method) || "GET".equals(method) ? null : BODIES.get(path);
        if(body == null) {
            this.perform(request(HttpMethod.valueOf(method), this.resolve(path)));
        } else {
            this.performWithBody(request(HttpMethod.valueOf(method), this.resolve(path)), body);
        }
    }

    private String resolve(final String path) {
        String resolved = this.apiBasePath.contextPath() + path;
        if(resolved.contains("{school}")) {
            resolved = resolved.replace("{school}", this.idOf("school:Lyra").toString());
        }
        if(resolved.contains("{teacher}")) {
            resolved = resolved.replace("{teacher}", this.idOf("teacher:Marta Ibáñez").toString());
        }
        return resolved;
    }

}
