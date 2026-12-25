package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class DeployScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "Deploy.java").toAbsolutePath();

    @TempDir
    private Path directory;

    @ParameterizedTest
    @CsvSource({
            "0.1.0-RC1,  '',        true,  true",
            "0.1.0-RC2,  0.1.0-RC1, true,  true",
            "0.1.0-RC10, 0.1.0-RC9, true,  true",
            "0.1.0,      0.1.0-RC2, true,  true",
            "0.10.0,     0.9.1,     true,  true",
            "0.1.0,      0.1.0,     true,  false",
            "0.1.0-RC3,  0.1.0,     true,  false",
            "0.1.1,      0.2.0-RC1, true,  false",
            "0.1.0,      0.2.0,     false, true",
    })
    void onlyAPersonGoesBack(final String version, final String running, final String onlyNewer, final String deploys) {
        final TinyRepository.Result result = this.deploy(version, running, onlyNewer);

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output().strip()).isEqualTo("deploy=" + deploys);
    }

    @Test
    void whatIsNoReleaseOrOfAnotherMajorVersionIsRefused() {
        assertThat(this.deploy("0.1.0-SNAPSHOT", "", "false").output()).contains("is no release");
        assertThat(this.deploy("1.0.0", "0.2.0", "false").output()).contains("not of the same major version");
        assertThat(this.deploy("0.1.0", "", "yes").output()).startsWith("Usage:");
        assertThat(this.deploy("0.1.0", "rc", "true").status()).isEqualTo(1);
    }

    @Test
    void productionTakesFinalVersionsAlone() {
        assertThat(this.deploy("0.1.0-RC1", "", "true", "production").output()).contains("final versions alone");
        assertThat(this.deploy("0.1.0", "", "true", "production").output().strip()).isEqualTo("deploy=true");
    }

    private TinyRepository.Result deploy(final String version, final String running, final String onlyNewer) {
        return this.deploy(version, running, onlyNewer, "staging");
    }

    private TinyRepository.Result deploy(
            final String version, final String running, final String onlyNewer, final String environment
    ) {
        final String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        return new TinyRepository(this.directory)
                .run(List.of(java, SCRIPT.toString(), version, running, onlyNewer, environment));
    }

}
