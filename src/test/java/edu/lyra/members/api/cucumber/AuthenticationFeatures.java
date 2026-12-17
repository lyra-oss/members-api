package edu.lyra.members.api.cucumber;

import java.util.UUID;
import java.util.stream.Stream;

import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.security.TokenClaims;
import io.cucumber.java.en.Given;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

public class AuthenticationFeatures {

    @Autowired
    private ScenarioContext scenarioContext;

    @Autowired
    private AdultRepository adultRepository;

    @Given("I am authenticated with {string} scope")
    public void iAmAuthenticatedWithScope(final String scopes) {
        this.authenticate(UUID.randomUUID().toString(), scopes);
    }

    private void authenticate(final String subject, final String commaSeparatedScopes, final String... roles) {
        final GrantedAuthority[] authorities = Stream.concat(
                Stream.of(commaSeparatedScopes.split(",")).map(scope -> "SCOPE_" + scope.strip()),
                Stream.of(roles).map(role -> "ROLE_" + role)
        ).map(SimpleGrantedAuthority::new).toArray(GrantedAuthority[]::new);
        this.scenarioContext.setJwtProcessor(
                jwt().jwt(builder -> builder.claim(TokenClaims.ID, subject)).authorities(authorities));
    }

    @Given("I am authenticated as {string} with {string} scope")
    public void iAmAuthenticatedAsWithScope(final String email, final String scopes) {
        this.authenticate(this.adultIdByMail(email), scopes, "parent");
    }

    private String adultIdByMail(final String email) {
        return this.adultRepository.findAll(Sort.unsorted()).stream().filter(adult -> adult.getMail().equals(email))
                                    .findFirst().orElseThrow().getId().toString();
    }

    @Given("I am authenticated as {string} without any role, with {string} scope")
    public void iAmAuthenticatedWithoutARole(final String email, final String scopes) {
        this.authenticate(this.adultIdByMail(email), scopes);
    }

    @Given("I am authenticated as teacher {string} with {string} scope")
    public void iAmAuthenticatedAsTeacherWithScope(final String teacherName, final String scopes) {
        this.authenticate(this.teacherId(teacherName), scopes, "teacher");
    }

    private String teacherId(final String teacherName) {
        final String location = this.scenarioContext.getLocation("teacher:" + teacherName);
        return location.substring(location.lastIndexOf('/') + 1);
    }

    @Given("I am authenticated as parent and teacher {string} with {string} scope")
    public void iAmAuthenticatedAsParentAndTeacherWithScope(final String name, final String scopes) {
        this.authenticate(this.teacherId(name), scopes, "parent", "teacher");
    }

    @Given("I am authenticated as an admin with {string} scope")
    public void iAmAuthenticatedAsAdminWithScope(final String scopes) {
        this.authenticate(UUID.randomUUID().toString(), scopes, "admin");
    }

}
