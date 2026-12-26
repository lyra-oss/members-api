package edu.lyra.members.api.release;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Which vulnerabilities scripts/scan-dependencies.sh fails on. */
class ScanDependenciesScriptTest extends VulnerabilityScriptFixture {

    @BeforeEach
    void aBranch() {
        this.repository.commit("pom.xml", pom(TOMCAT));
        this.repository.git("switch", "--quiet", "--create", "change");
    }

    @Test
    void aVulnerabilityThatTheChangeBringsFails() {
        this.repository.commit("pom.xml", pom(TOMCAT, found("jackson", "3.0", "CVE-2", "3.0.1", "3.1"),
                                              found("logback", "1.5", "CVE-3")));
        final TinyRepository.Result result = this.scan();
        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).contains("jackson 3.0: CVE-2 (High), fixed in 3.0.1, 3.1\n",
                                             "logback 1.5: CVE-3 (High), with no fix\n")
                                   .doesNotContain("tomcat");
    }

    @Test
    void theSameVulnerabilityInAnotherLibraryIsNew() {
        this.repository.commit("pom.xml", pom(TOMCAT, found("jetty", "12.0", "CVE-1")));
        assertThat(this.scan().status()).isEqualTo(1);
    }

    @Test
    void aVulnerabilityThatWasThereBeforeIsOnlyReported() {
        this.repository.commit("pom.xml", pom(found("tomcat", "11.0.1", "CVE-1", "11.0.2")));
        assertThat(this.scan().status()).isZero();
    }

    @Test
    void whatMainFixedInTheMeantimeIsNotTheChanges() {
        this.repository.write("pom.xml", pom(TOMCAT) + "\n");
        this.repository.git("commit", "--quiet", "--all", "--message", "a blank line");
        this.repository.git("switch", "--quiet", "main");
        this.repository.commit("pom.xml", pom());
        this.repository.git("switch", "--quiet", "change");
        assertThat(this.scan().status()).isZero();
    }

    @Test
    void aChangeOfSomethingElseComparesNothing() {
        this.repository.commit("README.md", "text\n");
        final TinyRepository.Result result = this.scan();
        assertThat(result.status()).isZero();
        assertThat(result.output()).contains("The dependencies are those of ");
        assertThat(this.repository.commands().calls()).hasSize(1);
    }

    @Test
    void gitHubGetsAReportThatItAccepts() {
        assertThat(this.scan().status()).isZero();
        assertThat(this.repository.directory().resolve("target/grype.sarif"))
                .content().contains("\"pom.xml\"").doesNotContain("cdx.json", "security-severity");
    }

    @Test
    void aFailureOfTheScannerIsNoReport() {
        this.repository.commands().add("grype", "exit 3");
        assertThat(this.scan().status()).isEqualTo(3);
    }

    @Test
    void theCopyOfTheBaseIsRemoved() {
        this.repository.commit("pom.xml", pom());
        assertThat(this.scan().status()).isZero();
        assertThat(this.repository.git("worktree", "list").lines()).hasSize(1);
    }

    private TinyRepository.Result scan() {
        return this.repository.run(List.of(script("scan-dependencies.sh"), "main"));
    }

}
