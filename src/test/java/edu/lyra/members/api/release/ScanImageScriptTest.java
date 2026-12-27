package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/** Which vulnerabilities scripts/scan-image.sh fails on. A fake OSV-Scanner answers with the findings of the test. */
class ScanImageScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "scan-image.sh").toAbsolutePath();

    private TinyRepository repository;

    @BeforeEach
    void aRepository(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
    }

    @Test
    void aCriticalVulnerabilityThatIsFixedFails() {
        this.osvScannerFinds(9.0, "Ubuntu:24.04:LTS", "\"fixed\": \"3.1\"", 1);
        final TinyRepository.Result result = this.scan();
        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).contains("openssl 3.0: USN-1, fixed in 3.1");
    }

    @ParameterizedTest
    @CsvSource(quoteCharacter = '`', textBlock = """
            8.9, Ubuntu:24.04:LTS, `"fixed": "3.1"`
            9.8, Ubuntu:24.04:LTS, `"introduced": "0"`
            9.8, Ubuntu:26.04:LTS, `"fixed": "3.1"`
            """)
    void aLesserOneOrOneWithoutAFixForItsReleaseIsOnlyReported(final double severity, final String release,
                                                               final String event) {
        this.osvScannerFinds(severity, release, event, 1);
        assertThat(this.scan().status()).isZero();
        assertThat(this.repository.directory().resolve("target/osv-image.sarif"))
                .content().contains("\"pom.xml\"").doesNotContain("dpkg");
    }

    @Test
    void aVulnerabilityOfTwoPackagesIsOneFinding() {
        final String result = """
                {"ruleId": "%s", "message": {"text": "openssl 3.0 has %1$s"},
                 "locations": [{"physicalLocation": {"artifactLocation": {"uri": "file:///var/lib/dpkg/%s"}}}]}""";
        this.repository.commands().add("osv-scanner", "echo '{\"runs\": [{\"results\": [%s, %s, %s]}]}'".formatted(
                result.formatted("USN-1", "libssl"), result.formatted("USN-1", "openssl"),
                result.formatted("USN-2", "openssl")));
        assertThat(this.scan().status()).isZero();
        assertThat(this.repository.directory().resolve("target/osv-image.sarif"))
                .content().containsOnlyOnce("openssl 3.0 has USN-1").containsOnlyOnce("openssl 3.0 has USN-2");
    }

    @Test
    void anImageWithoutVulnerabilitiesPasses() {
        this.repository.commands().add("osv-scanner", "echo '{\"runs\": [{\"results\": []}]}'");
        assertThat(this.scan().status()).isZero();
    }

    @Test
    void aFailureOfTheScannerIsNoReport() {
        this.osvScannerFinds(1.0, "Ubuntu:24.04:LTS", "\"fixed\": \"3.1\"", 127);
        assertThat(this.scan().status()).isEqualTo(127);
    }

    private TinyRepository.Result scan() {
        return this.repository.run(List.of(SCRIPT.toString(), "acme/api"));
    }

    /** One vulnerability of a package of Ubuntu 24.04, as OSV-Scanner writes it. */
    private void osvScannerFinds(final double severity, final String release, final String event, final int status) {
        this.repository.commands().add("osv-scanner", """
                case "$*" in
                  *sarif*) echo '{"runs": [{"results": [{"locations": [{"physicalLocation":
                                  {"artifactLocation": {"uri": "file:///var/lib/dpkg"}}}]}]}]}' ;;
                  *json*) echo '{"results": [{"packages": [{
                                  "package": {"name": "openssl", "version": "3.0", "ecosystem": "Ubuntu:24.04"},
                                  "groups": [{"ids": ["USN-1"], "max_severity": "%s"}],
                                  "vulnerabilities": [{"id": "USN-1", "affected": [{
                                    "package": {"name": "openssl", "ecosystem": "%s"},
                                    "ranges": [{"events": [{%s}]}]}]}]}]}]}' ;;
                esac
                exit %d""".formatted(severity, release, event, status));
    }

}
