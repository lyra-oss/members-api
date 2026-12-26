package edu.lyra.members.api;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** What the release job publishes of the migrations, and what the AWS build downloads and verifies before them. */
class MigrationPackageConsistencyTest extends InfrastructureFixture {

    private static final String BUILD = "infra/aws/modules/platform/migrations-package.tf";

    @Test
    void theBuildDownloadsWhatTheReleaseCarries() {
        final String release = valueIn(".github/workflows/publish.yml", "(?s)gh release create(.*?)--notes");
        for(final String kind : new String[]{".tar.gz", ".sigstore.json"}) {
            assertThat(release).contains("\"members-api-migrations-$TAG" + kind + "\"");
            assertThat(read(BUILD)).contains("\"$release/members-api-migrations-v$VERSION" + kind + "\"");
        }
    }

    @Test
    void theBuildExpectsTheSignatureOfTheWorkflowThatAttestsThePackage() {
        final String signer = valueIn(BUILD, "--signer-workflow lyra-oss/members-api/(\\S+)");

        assertThat(read(signer)).contains("subject-path: members-api-migrations-");
        assertThat(read(BUILD)).contains("--source-ref \"refs/tags/v$VERSION\"", "--source-digest \"$COMMIT\"");
    }

}
