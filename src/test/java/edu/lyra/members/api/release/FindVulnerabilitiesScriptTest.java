package edu.lyra.members.api.release;

import java.util.List;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/find-vulnerabilities.sh gives to the weekly job that fixes them. */
class FindVulnerabilitiesScriptTest extends VulnerabilityScriptFixture {

    @Test
    void whatANewVersionFixesIsListed() {
        this.repository.commit("pom.xml", pom(TOMCAT));
        assertThat(this.found()).singleElement().hasToString("""
                {"id":"CVE-1","title":"","severity":"high","package":"acme:tomcat","version":"11.0.0",\
                "cves":["CVE-1"],"fixedIn":["11.0.2"]}""");
    }

    @Test
    void whatGrypeHasFromTwoSourcesIsListedOnceWithItsFix() {
        this.repository.commit("pom.xml", pom(found("tomcat", "11.0.0", "CVE-1"), TOMCAT, TOMCAT));
        assertThat(this.found()).singleElement()
                                .extracting(finding -> finding.path("fixedIn").toString()).isEqualTo("[\"11.0.2\"]");
    }

    @Test
    void theSameVulnerabilityInTwoLibrariesIsTwo() {
        this.repository.commit("pom.xml", pom(TOMCAT, found("tomcat-websocket", "11.0.0", "CVE-1", "11.0.2")));
        assertThat(this.found()).hasSize(2);
    }

    @Test
    void whatHasNoReleasedFixIsLeftOut() {
        this.repository.commit("pom.xml", pom(found("tomcat", "11.0", "CVE-1"),
                                              found("jackson", "3.0", "CVE-2", "3.1.0-RC1"),
                                              found("postgresql", "42.7", "CVE-3", "42.8.0-M1")));
        assertThat(this.found()).isEmpty();
    }

    @Test
    void aFailureOfGrypeFailsTheSearch() {
        this.repository.commit("pom.xml", pom(TOMCAT));
        this.repository.commands().add("grype", "exit 3");
        assertThat(this.search().status()).isEqualTo(3);
    }

    private JsonNode found() {
        final TinyRepository.Result result = this.search();
        assertThat(result.status()).as(result.output()).isZero();
        return new JsonMapper().readTree(this.repository.directory().resolve("vulnerability-findings.json"));
    }

    private TinyRepository.Result search() {
        return this.repository.run(List.of(script("find-vulnerabilities.sh")));
    }

}
