package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/** Environments on AWS that a fake {@code scripts/aws-stack.sh} tells of, for the scripts that change them. */
abstract class AwsEnvironmentFixture {

    /** A commit, to put after the {@code @} of a release. */
    static final String COMMIT = "0123456789abcdef0123456789abcdef01234567";

    static final String IMAGES = "012345678901.dkr.ecr.eu-west-1.amazonaws.com/api";

    private static final String ENDPOINT = "\"endpoint\":\"https://api.example\"";

    TinyRepository repository;

    @BeforeEach
    void anEnvironmentWithNothing(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.repository.write("infra/aws/deployments.tfdeploy.hcl",
                              "deployment \"staging\" {\n}\ndeployment \"production\" {\n}\n");
        this.environmentsHave("{" + ENDPOINT + "}");
        this.stackThatApplies("");
    }

    /** What the environments run, as the output {@code services} of their deployments. */
    void environmentsRun(final String services) {
        this.environmentsHave("{" + ENDPOINT + ",\"services\":" + services + "}");
    }

    /** Fakes the script that drives the Stack: after it has recorded an apply, this is what it does. */
    void stackThatApplies(final String then) {
        final Path commands = this.repository.commands().directory();
        this.repository.write("scripts/aws-stack.sh", """
                case "$1" in
                    outputs) echo "read $2" >> '%1$s/calls'; cat '%1$s/outputs' ;;
                    apply)
                        services=$(sed -n "s/^    $2 = //p" infra/aws/releases.tfdeploy.hcl)
                        echo "applied $2 $services removed:${*:3}" >> '%1$s/calls'
                        %2$s ;;
                esac
                """.formatted(commands, then.isEmpty() ? ":" : then));
    }

    /** The changes of an environment: its name, what is to run in it and what may be deleted. */
    List<String> applied() {
        return this.repository.commands().calls().stream().filter(call -> call.startsWith("applied")).toList();
    }

    /** Runs a release script as the workflows do, with the repository of the images. */
    TinyRepository.Result withImages(final String script, final String... arguments) {
        return this.repository.run(Stream.concat(Stream.of("env", "IMAGE_REPOSITORY=" + IMAGES),
                                                 Scripts.command(script, arguments).stream()).toList());
    }

    static String service(final String major, final String release) {
        return "\"%s\" : { \"release\" : \"%s\", \"commit\" : \"%s\" }".formatted(major, release, COMMIT);
    }

    private void environmentsHave(final String outputs) {
        this.repository.commands().write("outputs", outputs);
    }

}
