package edu.lyra.members.api;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@code dependabot-fix.yml} runs with the rights of main on code that a branch chose, so it runs nothing of the
 * branch: {@code ci.yml} builds it, and leaves what a repair needs. If a job ever does run it, it can write nothing.
 */
class DependabotFixConsistencyTest extends InfrastructureFixture {

    private static final Map<String, Map<String, Object>> JOBS = Workflow.named("dependabot-fix.yml").jobs();

    // What starts code that is in the working directory.
    private static final Pattern RUNS_CODE = Pattern.compile("\\./|(?<![\\w/.-])(mvn|java|npm|npx|node|bun|bash|sh) ");

    static Stream<String> jobsOnTheBranch() {
        return JOBS.keySet().stream().filter(job -> checkouts(job).anyMatch(
                checkout -> checkout.containsKey("ref") && ! checkout.containsKey("path")));
    }

    static Stream<String> jobsWithClaude() {
        return JOBS.keySet().stream().filter(job -> claude(job).findAny().isPresent());
    }

    @Test
    void theJobsAreTheOnesThatTheseTestsHoldToTheirRights() {
        assertThat(jobsOnTheBranch()).containsExactlyInAnyOrder("fix", "write-migration");
        assertThat(jobsWithClaude()).containsExactlyInAnyOrder("fix", "write-migration");
    }

    @ParameterizedTest
    @MethodSource("jobsOnTheBranch")
    void noJobRunsCodeOfTheBranch(final String job) {
        assertThat(steps(job)).isNotEmpty().noneMatch(DependabotFixConsistencyTest::runsCode);
    }

    @ParameterizedTest
    @MethodSource("jobsOnTheBranch")
    void aJobOnTheBranchThatRunsItsCodeCanWriteNothing(final String job) {
        final boolean runsCode = steps(job).anyMatch(DependabotFixConsistencyTest::runsCode);

        // To sign in is to write: it gives a token of Claude's GitHub App.
        assertThat(permissions(job)).isNotEmpty().allSatisfy((permission, access) -> assertThat(access)
                .as("%s of %s", permission, job)
                .isEqualTo(permission.equals("id-token") && ! runsCode ? "write" : "read"));
        assertThat(JOBS.get(job)).doesNotContainKey("environment");
        assertThat(JOBS.get(job).toString()).doesNotContain("secrets.");
    }

    /** Its tools are all it can do, and a hook or a server in the settings of the branch would run without them. */
    @ParameterizedTest
    @MethodSource("jobsWithClaude")
    void claudeRunsNothingAndHoldsNoTokenThatWrites(final String job) {
        assertThat(claude(job)).singleElement().satisfies(inputs -> {
            assertThat(inputs).containsEntry("github_token", "${{ github.token }}")
                              .containsEntry("settings", "{\"disableAllHooks\": true}");
            assertThat(inputs.get("claude_args").toString())
                    .contains("--model ", "--setting-sources user ", "--strict-mcp-config ",
                              "--permission-mode default ", "--disallowedTools \"Bash\" ")
                    .containsPattern("--allowedTools \"Read\\(\\./\\*\\*\\)"
                                     + "(,Edit\\((pom\\.xml|src/|target/)[^)]*\\))+\"$");
        });
    }

    /** A link of the branch, to the environment of the job, would otherwise be read as Claude's notes and published. */
    @ParameterizedTest
    @MethodSource("jobsWithClaude")
    void theBranchLeavesNothingWhereClaudeWritesItsNotes(final String job) {
        final List<String> steps = steps(job).map(Object::toString).toList();
        final String firstWithTarget = steps.stream().filter(step -> step.contains("target")).findFirst().orElseThrow();

        assertThat(firstWithTarget).contains("rm -rf target");
    }

    /** A push gives a job of main, with the key, what a branch wrote: as files to commit, never as its own scripts. */
    @Test
    void theJobThatPushesRunsTheScriptsOfMain() {
        assertThat(checkouts("push").filter(checkout -> ! checkout.containsKey("path")))
                .singleElement().satisfies(checkout -> assertThat(checkout).doesNotContainKey("ref"));
        assertThat(JOBS.get("push").toString()).contains("./scripts/commit-branch-patch.sh branch")
                                               .doesNotContain("branch/", "working-directory");
        assertThat(permissions("push").values()).isNotEmpty().containsOnly("read");
    }

    @Test
    void aRepairThatDoesNotFitTheBranchIsReported() {
        assertThat(JOBS.get("push")).containsEntry("outputs", Map.of("failed", "${{ steps.push.outputs.failed }}"));
        assertThat(JOBS.get("report").get("needs").toString()).contains("push");
        assertThat(JOBS.get("report").get("if").toString()).contains("needs.push.outputs.failed");
    }

    @Test
    void noCheckoutLeavesItsToken() {
        assertThat(JOBS.keySet().stream().flatMap(DependabotFixConsistencyTest::checkouts))
                .isNotEmpty().allSatisfy(checkout -> assertThat(checkout).containsEntry("persist-credentials", false));
    }

    /** It repairs nothing, and fails nowhere, when it looks for an artifact that CI does not leave. */
    @ParameterizedTest
    @CsvSource({ "stale-api-artifacts, .github/actions/save-stale-api-artifacts/action.yml",
                 "missing-migration, .github/workflows/ci.yml" })
    void ciLeavesWhatTheRepairsTake(final String artifact, final String file) {
        assertThat(read(file)).contains("name: " + artifact + "\n");
        assertThat(steps("branch-gate").toList().toString()).contains("grep -qx " + artifact + " ");
        assertThat(JOBS.keySet().stream().flatMap(job -> inputs(job, "actions/download-artifact@")))
                .filteredOn(download -> artifact.equals(download.get("name")))
                .singleElement().satisfies(download -> assertThat(download).containsKeys("run-id", "github-token"));
    }

    private static boolean runsCode(final Map<String, Object> step) {
        return RUNS_CODE.matcher(step.getOrDefault("run", "").toString()).find()
               || step.getOrDefault("uses", "").toString().matches("[.$]/.*");
    }

    private static Stream<Map<String, Object>> checkouts(final String job) {
        return inputs(job, "actions/checkout@");
    }

    private static Stream<Map<String, Object>> claude(final String job) {
        return inputs(job, "anthropics/claude-code-action@");
    }

    @SuppressWarnings("unchecked")
    private static Stream<Map<String, Object>> inputs(final String job, final String action) {
        return steps(job).filter(step -> step.getOrDefault("uses", "").toString().startsWith(action))
                         .map(step -> (Map<String, Object>) step.getOrDefault("with", Map.of()));
    }

    @SuppressWarnings("unchecked")
    private static Stream<Map<String, Object>> steps(final String job) {
        return ((List<Map<String, Object>>) JOBS.get(job).get("steps")).stream();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> permissions(final String job) {
        return (Map<String, String>) JOBS.get(job).get("permissions");
    }

}
