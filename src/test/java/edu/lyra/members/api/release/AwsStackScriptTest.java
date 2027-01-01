package edu.lyra.members.api.release;

import java.nio.file.Path;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/aws-stack.sh reads of a deployment, and what it lets the Stack do. */
@Tag("infra")
@Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class AwsStackScriptTest extends AwsStackFixture {

    @Test
    void theOutputsAreThoseOfTheLastRunThatSucceeded() {
        this.hcpHas("succeeded", "abandoned", "no-op");

        final TinyRepository.Result result = this.stack("outputs", "staging");

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output().strip()).isEqualTo("{\"endpoint\":\"https://old.example\"}");
    }

    @Test
    void aDeploymentThatNeverSucceededHasNoOutputs() {
        this.hcpHas("failed", "abandoned", "no-op");

        assertThat(this.stack("outputs", "staging").output().strip()).isEqualTo("{}");
        assertThat(this.stack("outputs", "qa").output().strip()).isEqualTo("{}");
    }

    // Else a deployment would take it that nothing runs, and might remove what does.
    @ParameterizedTest
    @ValueSource(strings = {"/stacks?", "stack-configuration-summaries", "stack-deployment-groups",
                            "stack-deployment-runs", "stack-deployment-steps"})
    void whatCannotBeReadIsAFailureAndNoEmptyAnswer(final String refused) {
        this.hcpHas("succeeded", "succeeded", "no-op");
        this.hcpRefuses(refused);

        final TinyRepository.Result result = this.stack("outputs", "staging");

        assertThat(result.status()).as(result.output()).isNotZero();
        assertThat(result.output()).doesNotContain("{}");
    }

    @Test
    void anApplyCancelsTheRunsOfTheOtherDeploymentsAndApprovesItsOwn() {
        this.hcpHas("succeeded", "succeeded", "create");

        final TinyRepository.Result result = this.stack("apply", "staging");

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output()).contains("Run r3s succeeded after 1 round(s).");
        assertThat(this.calls("deployment-run cancel")).singleElement().asString().endsWith("=r3p");
        assertThat(this.calls("approve-all-plans")).singleElement().asString().endsWith("=g3s");
    }

    @ParameterizedTest
    @CsvSource({"'', 1", "v1, 1", "v0, 0"})
    void itDeletesOfALiveVersionOnlyWhatItWasToldTo(final String removed, final int status) {
        this.hcpHas("succeeded", "succeeded", "delete");

        final TinyRepository.Result result =
                removed.isEmpty() ? this.stack("apply", "staging") : this.stack("apply", "staging", removed);

        assertThat(result.status()).as(result.output()).isEqualTo(status);
        assertThat(this.calls("approve-all-plans")).hasSize(status == 0 ? 1 : 0);
        assertThat(result.output().contains("would delete what nobody asked to remove")).isEqualTo(status == 1);
    }

    @Test
    void aDeploymentThatTheStackDoesNotHaveIsNotApplied() {
        this.hcpHas("succeeded", "succeeded", "create");

        assertThat(this.stack("apply", "qa").output()).contains("There is no deployment qa.");
        assertThat(this.calls("approve-all-plans")).isEmpty();
    }

    @Test
    void whatItDoesNotKnowIsRefused() {
        assertThat(this.stack("destroy", "staging").output()).startsWith("usage:");
        assertThat(this.stack("apply", "Staging").output()).startsWith("usage:");
        assertThat(this.calls("")).isEmpty();
        assertThat(Path.of("scripts", "aws-stack.sh")).isExecutable();
    }

}
