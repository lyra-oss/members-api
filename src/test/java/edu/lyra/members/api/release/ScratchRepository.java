package edu.lyra.members.api.release;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A copy of this project in a git repository of its own, whose only remote is a bare one beside it: what is released
 * there reaches nobody.
 */
final class ScratchRepository {

    private final Path work;
    private final Path origin;

    ScratchRepository(final Path directory) throws Exception {
        this.work   = Files.createDirectory(directory.resolve("work"));
        this.origin = directory.resolve("origin.git");
        this.copyTheProject();
        this.run(directory, "git", "init", "--quiet", "--bare", this.origin.toString());
        this.git("init", "--quiet", "--initial-branch=main");
        this.git("config", "user.name", "Release test");
        this.git("config", "user.email", "release-test@example.org");
        this.git("config", "commit.gpgsign", "false");
        this.git("config", "tag.gpgsign", "false");
        this.git("remote", "add", "origin", this.origin.toUri().toString());
        final Path pom = this.work.resolve("pom.xml");
        Files.writeString(pom, Files.readString(pom).replace("scm:git:https://github.com/lyra-oss/members-api.git",
                                                             "scm:git:" + this.origin.toUri()));
        this.git("add", "--all");
        this.git("commit", "--quiet", "--message", "test: the project as it is");
        this.git("push", "--quiet", "origin", "main");
    }

    String git(final String... arguments) throws Exception {
        return this.run(this.work, Stream.concat(Stream.of("git"), Stream.of(arguments)).toArray(String[]::new));
    }

    String origin(final String... arguments) throws Exception {
        return this.run(this.origin, Stream.concat(Stream.of("git"), Stream.of(arguments)).toArray(String[]::new));
    }

    void maven(final String... arguments) throws Exception {
        this.run(this.work, Stream.concat(Stream.of("./mvnw", "-B", "-ntp", "-Dmaven.build.cache.enabled=false"),
                                          Stream.of(arguments)).toArray(String[]::new));
    }

    /** The files git tracks, and those it would: what is being changed is what gets tested. */
    private void copyTheProject() throws Exception {
        final Path   project = Path.of("").toAbsolutePath();
        final String files   = this.run(project, "git", "ls-files", "--cached", "--others", "--exclude-standard", "-z");
        for(final String file : List.of(files.split("\0"))) {
            final Path source = project.resolve(file);
            if(Files.exists(source)) {
                final Path target = this.work.resolve(file);
                Files.createDirectories(target.getParent());
                Files.copy(source, target, StandardCopyOption.COPY_ATTRIBUTES);
            }
        }
    }

    private String run(final Path directory, final String... command) throws IOException, InterruptedException {
        final Process process = new ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true)
                                                           .start();
        final String output = new String(process.getInputStream().readAllBytes());
        assertThat(process.waitFor()).as(output).isZero();
        return output.strip();
    }

}
