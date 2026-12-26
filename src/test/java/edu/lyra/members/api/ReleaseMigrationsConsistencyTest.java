package edu.lyra.members.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/** Every workflow that makes a release checks the migrations of the earlier ones before the release exists. */
class ReleaseMigrationsConsistencyTest
        extends InfrastructureFixture {

    private static final String CHECK = "run: java scripts/release/CheckReleaseMigrations.java";

    @ParameterizedTest
    @CsvSource({
            "release-cut.yml,   - name: Create the release branch",
            "release-close.yml, uses: ./.github/actions/push-release-tag",
    })
    void theCheckComesBeforeWhatMakesTheRelease(final String workflow, final String makes) {
        final String text = read(".github/workflows/" + workflow);

        assertThat(text).contains(CHECK, makes);
        assertThat(text.indexOf(CHECK)).isLessThan(text.indexOf(makes));
    }

    // A candidate is tagged once the "java" job passed, so the check is a step of that job.
    @Test
    void aCandidateIsTaggedOnlyAfterTheCheck() {
        final String ci = read(".github/workflows/ci.yml");

        assertThat(valueIn(".github/workflows/ci.yml",
                           "if: needs\\.changes\\.outputs\\.candidate == 'true'\\s+(" + CHECK + ")")).isEqualTo(CHECK);
        assertThat(ci.indexOf(CHECK)).isBetween(ci.indexOf("\n  java:\n"), ci.indexOf("\n  native:\n"));
        assertThat(ci).contains("needs.java.result == 'success'");
    }

}
