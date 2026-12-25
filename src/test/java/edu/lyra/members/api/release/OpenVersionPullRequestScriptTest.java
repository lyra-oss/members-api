package edu.lyra.members.api.release;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/OpenVersionPullRequest.java asks of GitHub, with a "gh" that only writes down what it is asked. */
class OpenVersionPullRequestScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "OpenVersionPullRequest.java").toAbsolutePath();

    @TempDir
    private Path directory;

    @TempDir
    private Path tools;

    @Test
    void theNewPomGoesToABranchOfItsOwnAsACommitForGitHubToSign() throws IOException {
        final TinyRepository repository = TinyRepository.in(this.directory);
        repository.commit("pom.xml", "<old/>\n");
        Files.writeString(this.directory.resolve("pom.xml"), "<new/>\n");
        final Path gh = Files.writeString(this.tools.resolve("gh"),
                                          "#!/bin/sh\necho \"$@\" >> \"$(dirname \"$0\")/calls\"\n");
        assertThat(gh.toFile().setExecutable(true)).isTrue();

        final String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        final TinyRepository.Result result = repository.run(
                List.of(java, SCRIPT.toString(), "release/v0.1.x", "0.1.1-SNAPSHOT"), environment -> {
                    environment.put("GITHUB_REPOSITORY", "acme/api");
                    environment.merge("PATH", this.tools.toString(), (old, ahead) -> ahead + File.pathSeparator + old);
                });

        assertThat(result.status()).as(result.output()).isZero();
        final List<String> calls = Files.readAllLines(this.tools.resolve("calls"));
        final String branch = "version/release-v0.1.x-0.1.1-SNAPSHOT";
        assertThat(calls).hasSize(3);
        assertThat(calls.get(0)).startsWith("api repos/acme/api/git/refs -f ref=refs/heads/" + branch);
        assertThat(calls.get(1)).contains("contents/pom.xml", "branch=" + branch, "content="
                        + Base64.getEncoder().encodeToString("<new/>\n".getBytes(StandardCharsets.UTF_8)))
                                .doesNotContain("author");
        assertThat(calls.get(2)).contains("base=release/v0.1.x", "title=build: start 0.1.1-SNAPSHOT");
    }

}
