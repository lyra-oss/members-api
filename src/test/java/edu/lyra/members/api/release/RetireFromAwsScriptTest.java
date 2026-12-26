package edu.lyra.members.api.release;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/release/RetireFromAws.java takes out of the environments and out of ECR. */
class RetireFromAwsScriptTest extends AwsEnvironmentFixture {

    private static final String REPOSITORY = "012345678901.dkr.ecr.eu-west-1.amazonaws.com/api";
    private static final String OTHER      = COMMIT.replace('0', 'f');
    private static final String RELEASES   = "0.1.0@" + COMMIT + " 0.1.0-RC1@" + OTHER;

    @Test
    void onlyTheLiveVersionsThatRunARetiredReleaseGo() {
        this.environmentsRun("{" + service("v0", "0.1.0-RC1") + "," + service("v1", "1.0.0") + "}");

        final TinyRepository.Result result = this.retire("remove", RELEASES, "staging production");

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output()).contains("- staging loses /v0, which runs 0.1.0-RC1")
                                   .contains("- production loses /v0, which runs 0.1.0-RC1");
        assertThat(this.applied()).containsExactly(
                "applied members-api-staging staging {" + service("v1", "1.0.0") + "}",
                "applied members-api-production production {" + service("v1", "1.0.0") + "}");
    }

    @Test
    void thePlanChangesNothing() {
        this.environmentsRun("{" + service("v0", "0.1.0") + "}");

        assertThat(this.retire("plan", RELEASES, "staging").output()).contains("- staging loses /v0");
        assertThat(this.applied()).isEmpty();
    }

    @Test
    void anEnvironmentWithNoneOfTheReleasesStaysAsItIs() {
        assertThat(this.retire("remove", RELEASES, "staging").status()).isZero();
        // It only starts like a retired one.
        this.environmentsRun("{" + service("v0", "0.1.0-RC10") + "}");
        assertThat(this.retire("remove", RELEASES, "staging").output()).doesNotContain("loses");
        assertThat(this.applied()).isEmpty();
    }

    @Test
    void onlyTheImagesThatEcrHasAreDeleted() {
        this.ecr("printf 'sha-" + OTHER + "\\tsha-ccc\\n'", "");

        final TinyRepository.Result result = this.retire("images", RELEASES, REPOSITORY);

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output()).contains("- Deleted from ECR: sha-" + OTHER);
        assertThat(this.repository.commands().calls()).last().asString()
                .startsWith("aws ecr batch-delete-image --repository-name api ")
                .endsWith(" --image-ids imageTag=sha-" + OTHER);
    }

    @Test
    void aRetirementThatRunsAgainFindsNoImages() {
        this.ecr("echo None", "exit 9");

        assertThat(this.retire("images", RELEASES, REPOSITORY))
                .returns(0, TinyRepository.Result::status)
                .satisfies(result -> assertThat(result.output()).contains("none of their images"));
    }

    @Test
    void anImageThatEcrKeepsFailsTheRetirement() {
        this.ecr("echo sha-" + COMMIT, "echo 'sha-1 ImageReferencedByManifestList'");

        assertThat(this.retire("images", RELEASES, REPOSITORY))
                .returns(1, TinyRepository.Result::status)
                .satisfies(result -> assertThat(result.output()).contains("ImageReferencedByManifestList"));
    }

    @Test
    void whatItDoesNotKnowIsRefused() {
        assertThat(this.retire("all", RELEASES, "staging").output()).startsWith("Usage:");
        assertThat(this.repository.script("RetireFromAws", "remove", RELEASES).output()).startsWith("Usage:");
        assertThat(this.retire("remove", "", "staging").output()).contains("is no <version>@<commit>");
        assertThat(this.retire("images", RELEASES, "file://" + REPOSITORY).output())
                .contains("is no repository in ECR");
        assertThat(this.repository.commands().calls()).isEmpty();
    }

    private void ecr(final String list, final String delete) {
        this.repository.commands().add("aws", """
                case "$*" in
                    *list-images*) %s ;;
                    *batch-delete-image*) %s ;;
                esac
                """.formatted(list, delete.isEmpty() ? ":" : delete));
    }

    private TinyRepository.Result retire(final String step, final String releases, final String place) {
        return this.repository.script("RetireFromAws", step, releases, place);
    }

}
