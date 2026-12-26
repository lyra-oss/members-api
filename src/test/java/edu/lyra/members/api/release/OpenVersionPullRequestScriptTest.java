package edu.lyra.members.api.release;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/OpenVersionPullRequest.java asks of GitHub, with a "gh" that only writes down what it is asked. */
class OpenVersionPullRequestScriptTest {

    @Test
    void theNewPomGoesToABranchOfItsOwnAsACommitForGitHubToSign(@TempDir final Path directory) {
        final TinyRepository repository = TinyRepository.in(directory);
        repository.commit("pom.xml", "<old/>\n");
        repository.write("pom.xml", "<new/>\n");

        final TinyRepository.Result result =
                repository.script("OpenVersionPullRequest", "release/v0.1.x", "0.1.1-SNAPSHOT");

        assertThat(result.status()).as(result.output()).isZero();
        final List<String> calls = repository.commands().calls();
        final String branch = "version/release-v0.1.x-0.1.1-SNAPSHOT";
        assertThat(calls).hasSize(3);
        assertThat(calls.get(0)).startsWith("gh api repos/acme/api/git/refs -f ref=refs/heads/" + branch);
        assertThat(calls.get(1)).contains("contents/pom.xml", "branch=" + branch, "content="
                        + Base64.getEncoder().encodeToString("<new/>\n".getBytes(StandardCharsets.UTF_8)))
                                .doesNotContain("author");
        assertThat(calls.get(2)).contains("base=release/v0.1.x", "title=build: start 0.1.1-SNAPSHOT");
    }

}
