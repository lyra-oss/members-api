package edu.lyra.members.api;

import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** The versions that Terraform files and workflows each pin on their own, and so must be changed together. */
class TerraformPinsConsistencyTest extends InfrastructureFixture {

    private static final List<String> REQUIREMENTS = List.of("infra/auth0/providers.tfcomponent.hcl",
                                                             "infra/auth0/modules/tenant/versions.tf",
                                                             "infra/auth0/modules/test-users/versions.tf",
                                                             "infra/auth0/test-users/versions.tf",
                                                             "infra/aws/environment/versions.tf",
                                                             "infra/aws/modules/platform/versions.tf",
                                                             "infra/aws/modules/registry/versions.tf",
                                                             "infra/aws/modules/service/versions.tf",
                                                             "infra/aws/registry/versions.tf",
                                                             "infra/github/versions.tf",
                                                             "infra/github/modules/repository/versions.tf");

    @Test
    void theWorkflowsInstallTheTerraformVersionTheStackAsksFor() {
        final String installed = valueIn(".github/actions/setup-terraform/action.yml",
                                         "terraform_version:\\s*'([^']+)'");
        assertThat(installed).isEqualTo(read("infra/auth0/.terraform-version").strip());
    }

    @ParameterizedTest
    @ValueSource(strings = {"auth0/auth0", "hashicorp/random", "hashicorp/aws", "integrations/github"})
    void everyFileRequiringAProviderAsksForTheSameVersionOfIt(final String source) {
        final Pattern pattern = Pattern.compile(
                "source\\s*=\\s*\"" + Pattern.quote(source) + "\"\\s*version\\s*=\\s*\"([^\"]+)\"");
        final Set<String> versions = REQUIREMENTS.stream().map(path -> pattern.matcher(read(path)))
                                                 .filter(Matcher::find).map(found -> found.group(1))
                                                 .collect(Collectors.toSet());
        assertThat(versions).as("versions of %s in %s", source, REQUIREMENTS).hasSize(1);
    }

}
