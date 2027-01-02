package edu.lyra.members.api;

import java.util.List;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Holds scripts/check-changes.sh to what CI checks, so that a check added there is known before a push too. */
@Tag("infra")
class CheckChangesCoverageTest {

    /** They need what a machine does not have: a native build, a token, or a release. */
    private static final Set<String> ONLY_IN_CI = Set.of("native", "analysis", "sonar", "push", "publish",
                                                         "release", "candidate");

    private static final String SONAR_ISSUES = "scripts/check-sonar-issues.sh";

    /**
     * No check of its own here: one reads SonarCloud's analysis of a pull request, which only CI makes; the other
     * plans the run, which this script does with plan-ci.sh.
     */
    private static final Set<String> NOT_CHECKS = Set.of(SONAR_ISSUES, "scripts/plan-run.sh");

    private static final Pattern PLANNED = Pattern.compile("(?m)^echo \"([\\w-]+)=");
    private static final Pattern SCRIPT  = Pattern.compile("scripts/\\w[\\w-]*\\.(?:sh|java)");

    private static final String CHECKS = InfrastructureFixture.read("scripts/check-changes.sh");

    @Test
    void everyJobOfThePlanIsCheckedOrIsForCiAlone() {
        final Set<String> planned = all(PLANNED, InfrastructureFixture.read("scripts/plan-ci.sh"));
        assertThat(planned).containsAll(ONLY_IN_CI).contains("java", "terraform");
        planned.removeAll(ONLY_IN_CI);
        assertThat(planned).isNotEmpty().allSatisfy(job -> assertThat(CHECKS).contains("needs " + job));
    }

    @Test
    void everyScriptThatTheJobsRunIsRun() {
        final Workflow ci = Workflow.named("ci.yml");
        final Set<String> scripts = all(SCRIPT, ci.jobs().get("java").toString());
        scripts.addAll(all(SCRIPT, ci.jobs().get("dependency-scan").toString()));
        scripts.addAll(all(SCRIPT, ci.jobs().get("lint").toString()));
        scripts.addAll(all(SCRIPT, ci.jobs().get("changes").toString()));
        scripts.addAll(all(SCRIPT, Workflow.named("terraform.yml").jobs().get("check").toString()));
        assertThat(scripts).contains("scripts/lint-migrations.sh", "scripts/CheckCoverage.java",
                                     "scripts/scan-infrastructure.sh", "scripts/lint-workflows.sh",
                                     "scripts/scan-secrets.sh", "scripts/scan-workflows.sh", SONAR_ISSUES);
        scripts.removeAll(NOT_CHECKS);
        assertThat(scripts).isNotEmpty().allSatisfy(script -> assertThat(CHECKS).contains(script));
    }

    // In the job that plans the run, which no change skips: any change can bring a file with other line endings.
    @Test
    void theLineEndingsAreCheckedForEveryChange() {
        final String changes = Workflow.named("ci.yml").jobs().get("changes").toString();
        assertThat(List.of(changes, CHECKS))
                .hasSize(2)
                .allSatisfy(runner -> assertThat(runner).contains("scripts/check-line-endings.sh"));
    }

    private static Set<String> all(final Pattern pattern, final String text) {
        return pattern.matcher(text).results().map(CheckChangesCoverageTest::named).collect(Collectors.toSet());
    }

    private static String named(final MatchResult match) {
        return match.group(match.groupCount());
    }

}
