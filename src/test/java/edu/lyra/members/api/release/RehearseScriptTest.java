package edu.lyra.members.api.release;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/release/Rehearse.java does to staging before a change of production. */
class RehearseScriptTest extends AwsEnvironmentFixture {

    @Test
    void itAppliesWhatRunsAndChecksThatEachVersionAnswers() {
        this.repository.commands().add("curl", "printf 401\n");
        this.environmentsRun("{" + service("v0", "0.1.0") + ", " + service("v1", "1.0.0") + "}");

        final TinyRepository.Result result = this.withImages("Rehearse", "staging");

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output()).contains("staging answers with this commit's infrastructure: v0, v1");
        assertThat(this.applied()).containsExactly(
                "applied staging {" + service("v0", "0.1.0") + ", " + service("v1", "1.0.0") + "} removed:");
        assertThat(this.repository.commands().calls())
                .anyMatch(call -> call.endsWith("https://api.example/v0/actuator/health"))
                .anyMatch(call -> call.endsWith("https://api.example/v1/actuator/health"));
    }

    @Test
    void aVersionThatStopsAnsweringStopsTheChangeOfProduction() {
        this.repository.commands().add("curl", "exit 22\n");
        this.environmentsRun("{" + service("v0", "0.1.0") + "}");

        assertThat(this.withImages("Rehearse", "staging"))
                .returns(1, TinyRepository.Result::status)
                .extracting(TinyRepository.Result::output).asString().doesNotContain("staging answers");
    }

    @Test
    void itTakesOneEnvironment() {
        assertThat(this.withImages("Rehearse").output()).startsWith("Usage:");
    }

}
