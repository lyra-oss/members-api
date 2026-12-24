package edu.lyra.members.api;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What scripts/aws-release.sh asks of Terraform and Docker, and in which order. No workflow runs it until there is an
 * account to release to, so these tests are all that does.
 */
class AwsReleaseScriptTest {

    private static final Path   SCRIPT   = Path.of("scripts", "aws-release.sh").toAbsolutePath();
    private static final Path   COMMAND  = Path.of("src", "test", "resources", "aws-release", "command.sh");
    private static final String COMMIT   = "0123456789abcdef0123456789abcdef01234567";
    private static final String REGISTRY = "123456789012.dkr.ecr.eu-west-1.amazonaws.com";
    private static final String IMAGE    = REGISTRY + "/members-api:sha-" + COMMIT;
    private static final String APPLY    = "apply -auto-approve ";
    private static final String PUSH     = "docker push " + IMAGE;

    @TempDir
    private Path commands;

    @BeforeEach
    void replaceTheCommands() throws IOException {
        for(final String name : List.of("terraform", "docker", "aws", "curl")) {
            final Path command = Files.copy(COMMAND, this.commands.resolve(name));
            assertThat(command.toFile().setExecutable(true)).isTrue();
        }
    }

    @Test
    void theFirstReleaseCreatesTheRegistryBeforeItPushesTheImage() throws Exception {
        assertThat(this.run(Map.of("FIRST", "true"), "push", "tested"))
                .containsSubsequence(APPLY + "-target=module.registry -var commit=" + COMMIT,
                                     "docker login --username AWS --password-stdin " + REGISTRY,
                                     "docker tag tested " + IMAGE, PUSH);
    }

    @Test
    void aLaterReleaseChangesNothingButTheImages() throws Exception {
        assertThat(this.run(Map.of(), "push", "tested")).contains(PUSH).noneMatch(call -> call.contains(APPLY));
    }

    @Test
    void anImageThatIsThereStaysWhenTheJobRunsAgain() throws Exception {
        assertThat(this.run(Map.of("PUSHED", "true"), "push", "tested")).doesNotContain(PUSH);
    }

    @Test
    void theLoginIsForTheRegionOfTheRegistry() throws Exception {
        assertThat(this.run(Map.of(), "push", "tested")).containsSequence("aws ecr get-login-password", "eu-west-1");
    }

    @Test
    void theJobLearnsWhichImageItPushed() throws Exception {
        this.run(Map.of(), "push", "tested");
        assertThat(this.commands.resolve("output"))
                .hasContent("name=" + REGISTRY + "/members-api\ndigest=sha256:0123\n");
    }

    @Test
    void aDeploymentSaysWhichCommitToRun() throws Exception {
        assertThat(this.run(Map.of(), "deploy")).endsWith(APPLY + "-var commit=" + COMMIT);
    }

    /** The calls the script made, those of Terraform without the directory it was told to work in. */
    private List<String> run(final Map<String, String> situation, final String... arguments) throws Exception {
        final Path calls = this.commands.resolve("calls");
        final ProcessBuilder builder = new ProcessBuilder(SCRIPT.toString());
        builder.command().addAll(List.of(arguments));
        builder.environment().putAll(situation);
        builder.environment().putAll(Map.of(
                "PATH", this.commands + ":" + System.getenv("PATH"), "CALLS", calls.toString(), "GITHUB_SHA", COMMIT,
                "GITHUB_OUTPUT", this.commands.resolve("output").toString(),
                "ACTIONS_ID_TOKEN_REQUEST_URL", "https://example.com/?a=b", "ACTIONS_ID_TOKEN_REQUEST_TOKEN", "token"));
        final Process process = builder.redirectErrorStream(true).start();
        final String log = new String(process.getInputStream().readAllBytes());
        assertThat(process.waitFor()).as(log).isZero();
        return Files.readAllLines(calls).stream()
                    .map(call -> call.replaceFirst("^terraform -chdir=\\S+ ", "")).toList();
    }

}
