package edu.lyra.members.api.release;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/release/Deploy.java lets a deployment do, and what it leaves running. */
class DeployScriptTest extends AwsEnvironmentFixture {

    @BeforeEach
    void anEntryPointThatAnswers() {
        this.repository.commands().add("curl", "printf 401\n");
    }

    @Test
    void theFirstReleaseOfAMajorVersionRunsBesideTheOthers() {
        this.environmentsRun("{" + service("v1", "1.4.0") + "}");

        final TinyRepository.Result result = this.deploy("0.1.0-RC1", "staging", "true");

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output()).contains("staging runs 0.1.0-RC1 at https://api.example/v0/");
        assertThat(this.applied()).containsExactly("applied staging {"
                                                   + service("v0", "0.1.0-RC1") + ", " + service("v1", "1.4.0")
                                                   + "} removed:");
    }

    @Test
    void theFirstDeploymentOfAnEnvironmentFindsNoOutputs() {
        assertThat(this.deploy("0.1.0", "production", "true").status()).isZero();
        assertThat(this.applied()).containsExactly(
                "applied production {" + service("v0", "0.1.0") + "} removed:");
    }

    @Test
    void oneUploadSaysWhatTheOtherEnvironmentRunsToo() {
        this.environmentsRun("{" + service("v1", "1.4.0") + "}");

        assertThat(this.deploy("0.1.0", "staging", "true").status()).isZero();

        assertThat(this.repository.directory().resolve("infra/aws/releases.tfdeploy.hcl")).content()
                .contains("image_repository = \"" + IMAGES + "\"")
                .contains("    production = {" + service("v1", "1.4.0") + "}\n");
    }

    // A second read that said less would allow the deletion of a live version.
    @Test
    void whatRunsAndWhatMayBeDeletedComeFromOneRead() {
        assertThat(this.deploy("0.1.0", "staging", "true").status()).isZero();

        // What runs there, then the endpoint after the change.
        assertThat(this.repository.commands().calls()).filteredOn("read staging"::equals).hasSize(2);
    }

    @ParameterizedTest
    @CsvSource({
            "0.1.0-RC2,  0.1.0-RC1, true,  true",
            "0.1.0-RC10, 0.1.0-RC9, true,  true",
            "0.1.0,      0.1.0-RC2, true,  true",
            "0.10.0,     0.9.1,     true,  true",
            "0.1.0,      0.1.0,     true,  false",
            "0.1.0-RC3,  0.1.0,     true,  false",
            "0.1.1,      0.2.0-RC1, true,  false",
            "0.1.0,      0.2.0,     false, true",
    })
    void onlyAPersonGoesBack(
            final String version, final String running, final String onlyNewer, final boolean deploys
    ) {
        this.environmentsRun("{" + service("v0", running) + "}");

        final TinyRepository.Result result = this.deploy(version, "staging", onlyNewer);

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(this.applied()).hasSize(deploys ? 1 : 0);
        assertThat(result.output().contains("v0 runs " + running + " in staging: " + version + " is not newer"))
                .isNotEqualTo(deploys);
    }

    @Test
    void whatIsNoReleaseIsRefusedBeforeAnythingRuns() {
        assertThat(this.deploy("0.1.0-SNAPSHOT", "staging", "false").output()).contains("is no <version>@<commit>");
        assertThat(this.repository.script("Deploy", "0.1.0", "staging", "true").status()).isEqualTo(1);
        assertThat(this.deploy("0.1.0", "staging", "yes").output()).startsWith("Usage:");
        assertThat(this.deploy("0.1.0", "Production", "true").output()).contains("is no environment");
        assertThat(this.deploy("0.1.0", "qa", "true").output()).contains("has no deployment qa");
        assertThat(this.deploy("0.1.0-RC1", "production", "true").output()).contains("final versions alone");
        assertThat(this.repository.commands().calls()).isEmpty();
    }

    @Test
    void aDeploymentThatDoesNotAnswerFails() {
        this.repository.commands().add("curl", "printf 404\n");
        assertThat(this.deploy("0.1.0", "staging", "true"))
                .returns(1, TinyRepository.Result::status)
                .satisfies(result -> assertThat(result.output()).contains("https://api.example/v0/ is not found"));

        this.repository.commands().add("curl", "exit 22\n");
        assertThat(this.deploy("0.1.0", "staging", "true").status()).isEqualTo(1);
    }

    @Test
    void aChangeThatFailsIsNotReportedAsDone() {
        this.stackThatApplies("exit 1");

        final TinyRepository.Result result = this.deploy("0.1.0", "staging", "true");

        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).doesNotContain("staging runs");
    }

    private TinyRepository.Result deploy(final String version, final String environment, final String onlyNewer) {
        return this.withImages("Deploy", version + "@" + COMMIT, environment, onlyNewer);
    }

}
