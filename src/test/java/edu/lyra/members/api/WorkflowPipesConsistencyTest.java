package edu.lyra.members.api;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GitHub runs a step without {@code pipefail} unless it names its shell, so a script that fails behind a pipe passes.
 * Where the script plans the build, nothing would run after it, and the check that a pull request needs would pass.
 */
class WorkflowPipesConsistencyTest extends InfrastructureFixture {

    @Test
    void aStepThatCopiesTheOutputOfAScriptFailsWithIt() {
        final List<Map<String, Object>> copying = Workflow.all().stream().flatMap(WorkflowPipesConsistencyTest::steps)
                .filter(step -> step.getOrDefault("run", "").toString().contains("| tee")).toList();

        assertThat(copying).isNotEmpty().allSatisfy(step -> assertThat(
                "bash".equals(step.get("shell")) || step.get("run").toString().contains("set -o pipefail")
                || step.get("run").toString().contains("set -euo pipefail")).as("%s", step.get("name")).isTrue());
    }

    @SuppressWarnings("unchecked")
    private static Stream<Map<String, Object>> steps(final Workflow workflow) {
        return workflow.jobs().values().stream()
                       .flatMap(job -> ((List<Map<String, Object>>) job.getOrDefault("steps", List.of())).stream());
    }

}
