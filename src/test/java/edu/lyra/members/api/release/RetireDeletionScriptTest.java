package edu.lyra.members.api.release;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/Retire.java deletes on GitHub, and in which order. */
class RetireDeletionScriptTest extends RetireScriptFixture {

    private static final String PACKAGE = "orgs/acme/packages/container/members-api/versions/";

    // The image of 0.1.0 with its attestation index and manifest, another version's image, and one release.
    private static final String PUBLISHED = """
            case "$*" in
                *"/releases?"*) printf '7\\tv0.1.0\\tsha256:package\\n' ;;
                *"/versions?"*) printf '1\\tsha256:image\\t%s sha-abc\\n' 0.1.0
                                printf '2\\tsha256:index\\tsha256-image\\n3\\tsha256:child\\t\\n'
                                printf '4\\tsha256:other\\t0.1.1-RC1\\n' ;;
                *"/attestations/"*"?per_page=1"*) echo 1 ;;
            esac
            """;

    @Test
    void theImageGoesAfterItsAttestationsAndTheReleaseAfterItsOwn() {
        this.repository.commands().add("gh", PUBLISHED);
        this.repository.commands().add("docker", "echo sha256:child\n");

        final TinyRepository.Result result = this.retire("artifacts", "0.1.0");

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(this.deleted()).containsExactly(
                "orgs/acme/attestations/digest/sha256:image", PACKAGE + 3, PACKAGE + 2, PACKAGE + 1,
                "orgs/acme/attestations/digest/sha256:package", "repos/acme/api/releases/7");
    }

    @Test
    void anImageThatAVersionWhichStaysAlsoHasIsNotDeleted() {
        this.repository.commands().add("gh", PUBLISHED.replace("%s sha-abc\\n' 0.1.0", "%s 0.1.1\\n' 0.1.0"));

        final TinyRepository.Result result = this.retire("artifacts", "0.1.0");

        assertThat(result.status()).isNotZero();
        assertThat(result.output()).contains("is also tagged");
        assertThat(this.deleted()).isEmpty();
    }

    @Test
    void whatIsGoneAlreadyIsPassedOver() {
        this.repository.commands().add("gh", """
                case "$*" in
                    *"/releases?"*) printf '7\\tv0.1.0\\tsha256:package\\n' ;;
                    *"/attestations/"*) echo '{"message":"Not Found","status":"404"}'; exit 1 ;;
                esac
                """);

        final TinyRepository.Result result = this.retire("artifacts", "0.1.0");

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(this.deleted()).containsExactly("repos/acme/api/releases/7");
    }

    @Test
    void aRefusalToListTheAttestationsStopsTheRetirement() {
        this.repository.commands().add("gh", """
                case "$*" in
                    *"/releases?"*) printf '7\\tv0.1.0\\tsha256:package\\n' ;;
                    *"/attestations/"*) echo '{"message":"Forbidden","status":"403"}'; exit 1 ;;
                esac
                """);

        assertThat(this.retire("artifacts", "0.1.0").status()).isNotZero();
        assertThat(this.deleted()).isEmpty();
    }

    @Test
    void theTagsOfTheVersionAndOfItsCandidatesAreDeleted() {
        assertThat(this.retire("tags", "0.1.0").status()).isZero();

        assertThat(this.deleted()).containsExactlyInAnyOrder("repos/acme/api/git/refs/tags/v0.1.0",
                                                             "repos/acme/api/git/refs/tags/v0.1.0-RC1");
    }

}
