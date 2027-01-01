package edu.lyra.members.api;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** The versions that Terraform files and workflows each pin on their own, and so must be changed together. */
class TerraformPinsConsistencyTest extends InfrastructureFixture {

    @ParameterizedTest
    @ValueSource(strings = {"infra/auth0", "infra/aws"})
    void theWorkflowsInstallTheTerraformVersionThatTheStackAsksFor(final String stack) {
        final String installed = valueIn(".github/actions/setup-terraform/action.yml",
                                         "terraform_version:\\s*'([^']+)'");
        assertThat(installed).isEqualTo(read(stack + "/.terraform-version").strip());
    }

    @ParameterizedTest
    @ValueSource(strings = {"auth0/auth0", "hashicorp/random", "hashicorp/aws", "integrations/github"})
    void everyFileRequiringAProviderAsksForTheSameVersionOfIt(final String source) {
        final Pattern pattern = Pattern.compile(
                "source\\s*=\\s*\"" + Pattern.quote(source) + "\"\\s*version\\s*=\\s*\"([^\"]+)\"");
        final Set<String> versions = terraformFiles().stream().map(path -> pattern.matcher(read(path)))
                                                     .filter(Matcher::find).map(found -> found.group(1))
                                                     .collect(Collectors.toSet());
        assertThat(versions).as("versions of %s", source).hasSize(1);
    }

    private static List<String> terraformFiles() {
        try(Stream<Path> files = Files.walk(Path.of("infra"))) {
            return files.map(Path::toString).filter(path -> path.endsWith(".tf") || path.endsWith(".hcl"))
                        .filter(path -> ! path.contains("/.terraform/")).toList();
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

}
