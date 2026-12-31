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
        final Object body = MachineRequests.body(method, path, this.idOf("school:Lyra"));
        if(body == null) {
            this.perform(request(HttpMethod.valueOf(method), this.resolve(path)));
        } else {
            this.performWithBody(request(HttpMethod.valueOf(method), this.resolve(path)), body);
        }
    }

    private String resolve(final String path) {
        final Map<String, String> records = Map.of(
                "{school}", "school:Lyra", "{classroom}", "classroom:1 A", "{kid}", "kid:Leo Ibáñez",
                "{teacher}", "teacher:Marta Ibáñez", "{parent}", "parent:Marta Ibáñez",
                "{adult}", "adult:Marta Ibáñez");
        String resolved = this.apiBasePath.contextPath() + path;
        for(final Map.Entry<String, String> record : records.entrySet()) {
            if(resolved.contains(record.getKey())) {
                resolved = resolved.replace(record.getKey(), this.idOf(record.getValue()).toString());
            }
        }
        return resolved;
    }

}
