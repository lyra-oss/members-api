package edu.lyra.members.api;

import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The environments differ in nothing but their account and their token issuer. Terraform does not validate the file of
 * the deployments: only an upload to HCP Terraform does.
 */
class StackDeploymentConsistencyTest extends InfrastructureFixture {

    private static final String  FILE       = "infra/aws/deployments.tfdeploy.hcl";
    private static final Pattern DEPLOYMENT = Pattern.compile("(?ms)^deployment \"([a-z]+)\" \\{(.+?)^}");

    @Test
    void everyDeploymentIsTheEnvironmentOfItsNameAndSetsEveryInput() {
        final List<String> inputs = Pattern.compile("(?m)^variable \"([a-z_]+)\"")
                .matcher(read("infra/aws/variables.tfcomponent.hcl")).results()
                .map(variable -> variable.group(1)).toList();
        final var deployments = DEPLOYMENT.matcher(read(FILE)).results().toList();

        assertThat(deployments).isNotEmpty().allSatisfy(deployment -> {
            assertThat(deployment.group(2)).containsPattern("environment\\s+= \"" + deployment.group(1) + "\"")
                                           .containsPattern("local\\.services\\." + deployment.group(1) + "\n");
            assertThat(Pattern.compile("(?m)^    ([a-z_]+)\\s+=").matcher(deployment.group(2)).results()
                              .map(input -> input.group(1))).containsExactlyInAnyOrderElementsOf(inputs);
        });
    }

}
