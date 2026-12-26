package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/** Environments on AWS that a fake {@code terraform} tells of, for the scripts that change them. */
abstract class AwsEnvironmentFixture {

    /** A commit, to put after the {@code @} of a release. */
    static final String COMMIT = "0123456789abcdef0123456789abcdef01234567";

    TinyRepository repository;

    @BeforeEach
    void anEnvironmentWithNothing(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.environmentsHave("{\"endpoint\":{\"value\":\"https://api.example\"}}");
    }

    /** What the environments run, as the output {@code services} of their workspace. */
    void environmentsRun(final String services) {
        this.environmentsHave("{\"services\":{\"value\":" + services + "}}");
    }

    /** The changes of an environment: its workspace, and what is to run in it. */
    List<String> applied() {
        return this.repository.commands().calls().stream().filter(call -> call.startsWith("applied")).toList();
    }

    static String service(final String major, final String release) {
        return "\"%s\":{\"release\":\"%s\",\"commit\":\"%s\"}".formatted(major, release, COMMIT);
    }

    // The outputs of a workspace that nothing was applied to have no "services".
    private void environmentsHave(final String outputs) {
        this.repository.commands().add("terraform", """
                case "$*" in
                    *" init") echo "Initializing" ;;
                    *" output -json") echo '%s' ;;
                    *" output -raw endpoint") printf https://api.example ;;
                    *" apply -auto-approve")
                        echo "applied $TF_WORKSPACE $TF_VAR_environment $TF_VAR_services" >> "$calls" ;;
                    *) exit 9 ;;
                esac
                """.formatted(outputs));
    }

}
