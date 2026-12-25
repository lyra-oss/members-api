package edu.lyra.members.api;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The token of HCP Terraform that can change what runs, and the settings of the repository, is a secret of environments
 * that take main alone. As a secret of the repository, a workflow of any branch could use it.
 */
class DeployTokenConsistencyTest
        extends InfrastructureFixture {

    private static final String TOKEN = "secrets.TF_DEPLOY_TOKEN";

    /** The environments that hold it: a job names one, or takes the one of a deployment. */
    private static final List<String> HOLDERS = List.of("infrastructure", "staging", "production");

    @Test
    void onlyAJobOfAnEnvironmentThatHoldsItUsesTheToken()
            throws IOException {
        try(Stream<Path> files = Files.list(Path.of(".github/workflows"))) {
            assertThat(files.map(Path::toString).filter(file -> read(file).contains(TOKEN)))
                    .isNotEmpty()
                    .allSatisfy(DeployTokenConsistencyTest::usesItFromAnEnvironment);
        }
    }

    @Test
    void thoseEnvironmentsTakeMainAlone() {
        final String environments = read("infra/github/modules/repository/environments.tf");
        assertThat(HOLDERS).allSatisfy(
                name -> assertThat(environments).containsPattern(name + "\\s*= \\{ branches = \\[\"main\"]"));
    }

    private static void usesItFromAnEnvironment(final String workflow) {
        final String[] parts = read(workflow).split("\njobs:\n", 2);

        // Set for the whole workflow, it would reach the jobs that have no environment.
        assertThat(parts[0]).as(workflow).doesNotContain(TOKEN);
        assertThat(parts[1].split("\n(?=  [a-z][a-z-]*:\n)"))
                .filteredOn(job -> job.contains(TOKEN))
                .allSatisfy(job -> assertThat(job)
                        .as(workflow)
                        .containsPattern("\n    environment: (infrastructure|\\$\\{\\{ inputs\\.environment }})\n"));
    }

}
