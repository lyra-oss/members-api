package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/require-terraform-plan.sh lets be applied. */
@Tag("infra")
class RequireTerraformPlanScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "require-terraform-plan.sh").toAbsolutePath();

    private TinyRepository repository;

    @BeforeEach
    void aRepository(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
    }

    @Test
    void aCommitWhosePlanSucceededIsApplied() {
        this.repository.commands().add("gh", "echo 1");

        final TinyRepository.Result result = this.require();

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output()).contains("succeeded on abc123");
        // Every run of the check, not the latest: the run of main skips its own.
        assertThat(this.repository.commands().calls()).singleElement().asString()
                .contains("repos/acme/api/commits/abc123/check-runs", "check_name=Terraform / Plan", "filter=all");
    }

    @Test
    void aCommitWithoutSuchAPlanIsNot() {
        this.repository.commands().add("gh", "echo 0");

        assertThat(this.require())
                .returns(1, TinyRepository.Result::status)
                .satisfies(result -> assertThat(result.output()).contains("nothing is applied"));
    }

    @Test
    void nothingIsAppliedWhenGitHubCannotSay() {
        this.repository.commands().add("gh", "echo 'HTTP 403' >&2; exit 1");

        assertThat(this.require().status()).isNotZero();
    }

    private TinyRepository.Result require() {
        return this.repository.run(List.of("env", "GITHUB_REPOSITORY=acme/api", "GITHUB_SHA=abc123",
                                           SCRIPT.toString()));
    }

}
