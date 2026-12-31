package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** When scripts/check-sonar-issues.sh lets a pull request through. A fake "curl" answers as SonarCloud would. */
class CheckSonarIssuesScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "check-sonar-issues.sh").toAbsolutePath();

    private TinyRepository repository;

    @BeforeEach
    void aDirectoryToRunIn(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
    }

    @Test
    void aPullRequestWithNoOpenIssuePasses() {
        this.sonarCloudAnswers("{\"total\": 0, \"issues\": []}");
        final TinyRepository.Result result = this.check();
        assertThat(result.status()).as(result.output()).isZero();
        assertThat(this.repository.commands().calls()).singleElement().asString()
                .contains("componentKeys=lyra-oss_members-api", "resolved=false", "pullRequest=7");
    }

    @Test
    void anOpenIssueFailsAndIsShownOnItsLine() {
        this.sonarCloudAnswers("""
                {"total": 1, "issues": [
                  {"component": "lyra-oss_members-api:src/A.java", "line": 3, "rule": "java:S1",
                   "message": "Fix 50% of it"}]}""");
        final TinyRepository.Result result = this.check();
        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).contains("::error file=src/A.java,line=3::java:S1 Fix 50%25 of it");
    }

    @Test
    void anAnswerThatDoesNotCountTheIssuesFails() {
        this.sonarCloudAnswers("{\"errors\": [{\"msg\": \"nope\"}]}");
        assertThat(this.check().status()).isNotZero();
    }

    @Test
    void noAnswerFails() {
        this.repository.commands().add("curl", "exit 22");
        assertThat(this.check().status()).isNotZero();
    }

    private void sonarCloudAnswers(final String body) {
        this.repository.commands().write("answer.json", body);
        this.repository.commands().add("curl", "cat \"$(dirname \"$0\")/answer.json\"");
    }

    private TinyRepository.Result check() {
        return this.repository.run(List.of("env", "SONAR_HOST_URL=https://sonar.test", SCRIPT.toString(), "7"));
    }

}
