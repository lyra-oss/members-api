package edu.lyra.members.api.release;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/find-vulnerabilities.sh gives to the weekly job that fixes them. */
class FindVulnerabilitiesScriptTest extends VulnerabilityScriptFixture {

    @BeforeEach
    void aSnykThatFindsNothing() {
        this.snykFinds(0);
    }

    @Test
    void whatBothFindIsListedOnce() {
        this.repository.commit("pom.xml", pom(TOMCAT));
        this.snykFinds(1, snyk("SNYK-1", "acme:tomcat", "CVE-1", "11.0.2"));
        assertThat(this.found()).extracting(finding -> finding.path("id").asString()).containsExactly("SNYK-1");
    }

    @Test
    void whatGrypeHasFromTwoSourcesIsListedOnce() {
        this.repository.commit("pom.xml", pom(TOMCAT, found("tomcat", "11.0.0", "CVE-1", "10.1.4", "11.0.2")));
        assertThat(this.found()).hasSize(1);
    }

    @Test
    void whatOnlyOneOfThemFindsIsListedToo() {
        this.repository.commit("pom.xml", pom(TOMCAT, found("logback", "1.5", "CVE-3", "1.5.1")));
        this.snykFinds(1, snyk("SNYK-1", "acme:tomcat", "CVE-1", "11.0.2"),
                       snyk("SNYK-2", "acme:postgresql", "CVE-2", "42.8"));
        assertThat(this.found()).extracting(finding -> finding.path("package").asString())
                                .containsExactly("acme:tomcat", "acme:postgresql", "acme:logback");
    }

    @Test
    void theSameVulnerabilityInTwoLibrariesIsTwo() {
        this.repository.commit("pom.xml", pom(TOMCAT));
        this.snykFinds(1, snyk("SNYK-1", "acme:tomcat-websocket", "CVE-1", "11.0.2"));
        assertThat(this.found()).hasSize(2);
    }

    @Test
    void whatHasNoReleasedFixIsLeftOut() {
        this.repository.commit("pom.xml", pom(found("tomcat", "11.0", "CVE-1"),
                                              found("jackson", "3.0", "CVE-2", "3.1.0-RC1")));
        this.snykFinds(1, snyk("SNYK-1", "acme:postgresql", "CVE-3", "42.8.0-M1"));
        assertThat(this.found()).isEmpty();
    }

    @Test
    void aFailureOfSnykFailsTheSearch() {
        this.repository.commit("pom.xml", pom(TOMCAT));
        this.snykFinds(2);
        assertThat(this.search("SNYK_TOKEN=x").status()).isEqualTo(2);
    }

    @Test
    void withoutATokenOnlyGrypeLooks() {
        this.repository.commit("pom.xml", pom(TOMCAT));
        assertThat(this.search("SNYK_TOKEN=").output())
                .contains("only Grype looks", "Vulnerable libraries that can be fixed: 1");
        assertThat(this.repository.commands().calls()).noneMatch(call -> call.startsWith("snyk"));
    }

    private JsonNode found() {
        final TinyRepository.Result result = this.search("SNYK_TOKEN=x");
        assertThat(result.status()).as(result.output()).isZero();
        return new JsonMapper().readTree(this.repository.directory().resolve("vulnerability-findings.json"));
    }

    private TinyRepository.Result search(final String token) {
        return this.repository.run(List.of("env", token, script("find-vulnerabilities.sh")));
    }

    private void snykFinds(final int status, final String... vulnerabilities) {
        this.repository.commands().write("snyk.json", "{\"vulnerabilities\": [%s]}".formatted(
                String.join(", ", vulnerabilities)));
        this.repository.commands().add("snyk", """
                cp "$(dirname "$0")/snyk.json" "${2#--json-file-output=}"
                exit %d""".formatted(status));
    }

    /** A vulnerability of a library, as Snyk writes it. */
    private static String snyk(final String id, final String library, final String cve, final String fixedIn) {
        return """
               {"id": "%s", "title": "A title", "severity": "high", "packageName": "%s", "version": "1.0",
                "identifiers": {"CVE": ["%s"]}, "fixedIn": ["%s"], "from": ["acme:api", "%2$s"]}
               """.formatted(id, library, cve, fixedIn).strip();
    }

}
