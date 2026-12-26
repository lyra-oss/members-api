package edu.lyra.members.api.release;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/release/CopyReleaseImage.java verifies, and what it accepts as copied. */
class CopyReleaseImageScriptTest {

    private static final String TARGET = "012345678901.dkr.ecr.eu-west-1.amazonaws.com/api";

    private TinyRepository repository;
    private String         commit;

    @BeforeEach
    void aRelease(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.repository.commit("pom.xml", TinyRepository.pom("0.1.0"));
        this.repository.git("tag", "--annotate", "--message", "0.1.0", "v0.1.0");
        this.commit = this.repository.git("rev-parse", "HEAD");
    }

    @Test
    void theImageThatWasPublishedFromTheTagIsCopiedUnderItsCommit() {
        this.ecr("", "echo sha256:built > \"$0.ecr\"");

        final TinyRepository.Result result = this.copy();

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output()).contains("release=0.1.0@" + this.commit);
        assertThat(this.repository.commands().calls())
                .contains("gh attestation verify oci://ghcr.io/acme/api@sha256:built --repo acme/api"
                          + " --signer-workflow acme/api/.github/workflows/publish.yml --source-ref refs/tags/v0.1.0"
                          + " --source-digest " + this.commit + " --deny-self-hosted-runners")
                .contains("docker buildx imagetools create --prefer-index=false --tag " + TARGET + ":sha-"
                          + this.commit + " ghcr.io/acme/api@sha256:built");
    }

    @Test
    void anImageThatIsThereIsOnlyChecked() {
        this.ecr("sha256:built", "exit 9");
        assertThat(this.copy().status()).isZero();
        assertThat(this.repository.commands().calls()).noneMatch(call -> call.contains("imagetools create"));

        this.ecr("sha256:other", "exit 9");
        assertThat(this.copy()).returns(1, TinyRepository.Result::status).satisfies(
                result -> assertThat(result.output()).contains("ECR has sha256:other for this commit"));
    }

    @Test
    void aCopyThatLosesTheRaceIsFineWhenEcrHasTheSameImage() {
        this.ecr("", "echo sha256:built > \"$0.ecr\"; exit 1");
        assertThat(this.copy().status()).isZero();

        this.ecr("", "echo sha256:other > \"$0.ecr\"; exit 1");
        assertThat(this.copy().status()).isEqualTo(1);

        this.ecr("", "exit 1");
        assertThat(this.copy().status()).isEqualTo(1);
    }

    @Test
    void anImageThatIsNotVerifiedOrNotPublishedIsNotCopied() {
        this.ecr("", "exit 9");
        this.repository.commands().add("gh", "[ \"$1\" != attestation ]\n");
        assertThat(this.copy().status()).isEqualTo(1);

        this.repository.commands().add("gh", "[ \"$1\" != api ]\n");
        assertThat(this.copy().status()).isEqualTo(1);
        assertThat(this.repository.script("CopyReleaseImage", "latest", TARGET).output()).contains("is no release");
        assertThat(this.repository.script("CopyReleaseImage", "0.1.0", "--builder=" + TARGET).output())
                .contains("is no repository in ECR");
        assertThat(this.repository.commands().calls()).noneMatch(call -> call.contains("imagetools create"));
    }

    // GitHub's registry has the image that was built. The file "docker.ecr" holds the digest that ECR has.
    private void ecr(final String digest, final String create) {
        this.repository.commands().add("docker", """
                case "$*" in
                    *"imagetools create"*) %s ;;
                    *"inspect ghcr.io/"*) echo sha256:built ;;
                    *) [ -s "$0.ecr" ] && cat "$0.ecr" ;;
                esac
                """.formatted(create));
        this.repository.commands().write("docker.ecr", digest);
    }

    private TinyRepository.Result copy() {
        return this.repository.script("CopyReleaseImage", "0.1.0", TARGET);
    }

}
