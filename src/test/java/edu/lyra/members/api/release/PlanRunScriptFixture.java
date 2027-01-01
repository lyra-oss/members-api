package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** A main whose last commit changed a Terraform file, and nothing else, for scripts/plan-run.sh. */
abstract class PlanRunScriptFixture {

    static final String UNKNOWN = "0000000000000000000000000000000000000000";

    private static final Path SCRIPT = Path.of("scripts", "plan-run.sh").toAbsolutePath();

    TinyRepository repository;
    String         first;
    String         second;

    @BeforeEach
    void aMainWithTwoCommits(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.repository.commit("README.md", "one\n");
        this.first = this.repository.git("rev-parse", "HEAD");
        this.repository.commit("infra/auth0/main.tf", "two\n");
        this.second = this.repository.git("rev-parse", "HEAD");
        this.repository.git("update-ref", "refs/remotes/origin/main", this.first);
    }

    List<String> plan(final String... variables) {
        final TinyRepository.Result result = this.run(variables);
        assertThat(result.status()).as(result.output()).isZero();
        return result.output().lines().toList();
    }

    TinyRepository.Result run(final String... variables) {
        return this.repository.run(Stream.of(
                Stream.of("env", "--unset=EVENT", "BEFORE=", "GITHUB_ACTOR=someone", "GITHUB_REPOSITORY_OWNER=acme",
                          "GITHUB_SHA=" + this.second),
                Stream.of(variables), Stream.of(SCRIPT.toString())).flatMap(part -> part).toList());
    }

}
