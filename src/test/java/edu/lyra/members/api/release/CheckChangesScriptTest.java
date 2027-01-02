package edu.lyra.members.api.release;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Which checks scripts/check-changes.sh runs for a change. The plan is the real one; the checks do nothing, but for the
 * one that a test makes fail.
 */
class CheckChangesScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "check-changes.sh").toAbsolutePath();
    private static final Path PLAN   = Path.of("scripts", "plan-ci.sh").toAbsolutePath();

    private static final String CODE = "src/main/java/acme/Kid.java";

    private TinyRepository repository;

    @BeforeEach
    void aRepositoryWhoseChecksPass(@TempDir final Path directory) throws IOException {
        this.repository = TinyRepository.in(directory);
        this.repository.write(".gitignore", "target/\n");
        this.repository.write("src/test/k6/package.json", "{}\n");
        this.executable("scripts/plan-ci.sh", Files.readString(PLAN));
        Stream.of("mvnw", "scripts/check-applied-migrations.sh", "scripts/lint-migrations.sh",
                  "scripts/check-api-compatibility.sh", "scripts/generate-api-artifacts.sh",
                  "scripts/mutate-changes.sh", "scripts/scan-infrastructure.sh", "scripts/scan-dependencies.sh",
                  "scripts/check-line-endings.sh", "scripts/lint-workflows.sh", "scripts/scan-secrets.sh",
                  "scripts/scan-workflows.sh")
              .forEach(file -> this.executable(file, "#!/bin/sh\n"));
        Stream.of("java", "curl", "actionlint", "shellcheck", "terraform", "jq", "postman", "npm", "docker")
              .forEach(command -> this.repository.commands().add(command, ""));
        this.repository.git("add", ".");
        this.repository.git("commit", "--quiet", "--message", "start");
        this.repository.git("switch", "--quiet", "--create", "change");
    }

    @Test
    void whatDidNotChangeNeedsNoCheck() {
        assertThat(this.check(0)).startsWith("Nothing changed since");
    }

    @Test
    void aTextNeedsTheChecksOfEveryChangeAlone() {
        this.repository.commit("README.md", "Text\n");
        assertThat(checksOf(this.check(0))).containsExactly("formatting ok", "line endings ok", "secrets ok");
    }

    @Test
    void aClassThatIsNotCommittedNeedsTheTestsOfTheCode() {
        this.repository.write(CODE, "class Kid {}\n");
        assertThat(checksOf(this.check(0))).containsExactly(
                "formatting ok", "line endings ok", "secrets ok", "applied migrations ok", "migrations ok",
                "clients of the api ok", "unit tests ok",
                "coverage ok", "api artifacts ok", "mutation tests ok", "k6 types ok");
    }

    @Test
    void theQuickOnesLeaveOutWhatTakesMinutes() {
        this.repository.write(CODE, "class Kid {}\n");
        assertThat(checksOf(this.check(0, "--quick", "main"))).containsExactly(
                "formatting ok", "line endings ok", "secrets ok", "applied migrations ok", "migrations ok",
                "clients of the api ok");
    }

    @Test
    void eachOtherKindOfFileNeedsItsOwn() {
        this.repository.commit("infra/github/.terraform.lock.hcl", "\n");
        this.repository.commit("postman/x.yaml", "\n");
        this.repository.commit("src/test/k6/package.json", "{ }\n");
        this.repository.commit(".grype.yaml", "\n");
        this.repository.commit(".github/actionlint.yaml", "\n");
        assertThat(checksOf(this.check(0))).containsExactly(
                "formatting ok", "line endings ok", "secrets ok", "workflows ok", "shell scripts ok",
                "workflow security ok", "terraform format ok",
                "api artifacts ok",
                "k6 types ok", "infrastructure tests ok", "insecure settings ok", "dependencies ok");
    }

    @Test
    void aFailureShowsItsOutputAndDoesNotStopTheOthers() {
        this.repository.commit(CODE, "class Kid {}\n");
        this.executable("scripts/lint-migrations.sh", "#!/bin/sh\necho the reason\nexit 3\n");
        final String output = this.check(1);
        assertThat(output).contains("== migrations\nthe reason\n");
        assertThat(checksOf(output)).contains("migrations FAILED: target/checks/migrations.log", "unit tests ok",
                                              "k6 types ok");
    }

    @Test
    void whatCannotRunHereIsNeitherAFailureNorASuccess() {
        this.repository.commit(CODE, "class Kid {}\n");
        this.repository.commit("infra/github/main.tf", "\n");
        this.repository.commands().add("docker", "exit 1");
        final String output = this.check(0);
        assertThat(checksOf(output)).contains("insecure settings NOT RUN: it needs docker", "unit tests ok");
        assertThat(output).contains("The contract test was skipped: it needs docker");
    }

    private String check(final int status, final String... arguments) {
        final List<String> command = new ArrayList<>(List.of(SCRIPT.toString()));
        command.addAll(arguments.length == 0 ? List.of("main") : List.of(arguments));
        final TinyRepository.Result result = this.repository.run(command);
        assertThat(result.status()).as(result.output()).isEqualTo(status);
        return result.output();
    }

    /** The final list without the seconds: a name takes 24 characters and the seconds 5, and then comes the outcome. */
    private static List<String> checksOf(final String output) {
        return output.lines().filter(line -> line.startsWith("s  ", 29))
                     .map(line -> line.substring(0, 24).strip() + " " + line.substring(32)).toList();
    }

    private void executable(final String file, final String content) {
        this.repository.write(file, content);
        assertThat(this.repository.directory().resolve(file).toFile().setExecutable(true)).isTrue();
    }

}
