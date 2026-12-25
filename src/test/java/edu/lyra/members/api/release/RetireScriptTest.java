package edu.lyra.members.api.release;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/Retire.java agrees to retire. */
class RetireScriptTest extends RetireScriptFixture {

    @Test
    void thePlanNamesTheVersionAndItsCandidates() {
        this.repository.git("tag", "v0.1.0-RCx", "v0.1.0");

        final TinyRepository.Result result = this.retire("plan", "0.1.0");

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output()).contains("- `v0.1.0`", "- `v0.1.0-RC1`").doesNotContain("v0.1.1", "RCx");
        assertThat(this.deleted()).isEmpty();
    }

    @Test
    void theReleasesAreNamedWithTheCommitsOfTheirTags() {
        final TinyRepository.Result result = this.retire("releases", "0.1.0");

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output().strip()).matches(
                "\\[\\{\"release\":\"0\\.1\\.0\",\"commit\":\"[0-9a-f]{40}\"},"
                + "\\{\"release\":\"0\\.1\\.0-RC1\",\"commit\":\"[0-9a-f]{40}\"}]");
    }

    @Test
    void somethingElseThanAReleasedVersionIsRefused() {
        assertThat(this.retire("plan", "0.1.0-RC1").output()).startsWith("Usage:");
        assertThat(this.retire("remove", "0.1.0").output()).startsWith("Usage:");
        assertThat(this.retire("tags", "0.2.0").output()).contains("has no release and no candidate");
    }

    @Test
    void aVersionWithAMigrationThatMainDoesNotHaveAsItIsStays() {
        this.repository.commit(MIGRATION, "create table a (id bigint);\n");
        this.repository.git("update-ref", "refs/remotes/origin/main", "HEAD");

        final TinyRepository.Result result = this.retire("tags", "0.1.0");

        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).contains("not on main as they are", MIGRATION);
        assertThat(this.deleted()).isEmpty();
    }

    @Test
    void aVersionThatItsBranchWouldReleaseAgainStays() {
        this.repository.git("update-ref", "refs/remotes/origin/release/v0.1.x", "origin/main");
        this.repository.git("tag", "--delete", "v0.1.0");

        assertThat(this.retire("plan", "0.1.0").output()).contains("is still at 0.1.0-SNAPSHOT");
    }

}
