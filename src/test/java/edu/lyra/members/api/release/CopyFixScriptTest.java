package edu.lyra.members.api.release;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Which pushes scripts/release/CopyFix.java copies, and where to. */
class CopyFixScriptTest extends CopyFixScriptFixture {

    @Test
    void aFixGoesToMainAndToTheNewerLinesThatHaveARelease() {
        this.line("v0.0.x");
        this.line("v0.2.x");
        this.line("v0.3.x");
        this.repository.git("tag", "v0.0.1", "origin/main");
        this.repository.git("tag", "v0.2.0-RC1", "origin/main");
        final String before = this.head();
        this.repository.commit("src/Fix.java", "class Fix { }\n");

        final TinyRepository.Result result = this.copySince(before);

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(this.pullRequests()).satisfiesExactlyInAnyOrder(
                main -> assertThat(main).contains(
                        "inputs[base]=main", "inputs[title]=change src/Fix.java (copied from release/v0.1.x)"),
                newer -> assertThat(newer).contains(
                        "inputs[base]=release/v0.2.x", "inputs[head]=copy/release-v0.2.x-"));
        assertThat(this.calls()).anySatisfy(call -> assertThat(call).contains("tree[][path]=src/Fix.java"));
        assertThat(result.output()).contains("- `main`: copied to `copy/main-", "- `release/v0.2.x`: copied to ");
    }

    @Test
    void aValueThatIsNoCommitIdNeverReachesGit() {
        final TinyRepository.Result result = this.copySince("--output=written");

        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).startsWith("Usage:");
        assertThat(this.repository.directory()).isDirectoryNotContaining("glob:**written*");
    }

    @Test
    void aPushThatOnlyMovedTheVersionIsNotCopied() {
        final String before = this.head();
        this.repository.commit("pom.xml", POM.formatted("0.1.2-SNAPSHOT", "Members"));

        assertThat(this.copySince(before).output()).contains("Nothing to copy");
        assertThat(this.calls()).isEmpty();
    }

    @Test
    void aCopyIsNotCopiedAgain() {
        final String before = this.head();
        this.repository.commit("src/Fix.java", "class Fix { }\n");
        this.repository.git("commit", "--quiet", "--amend", "--message",
                            "fix: a (copied from release/v0.0.x) (#12)");

        assertThat(this.copySince(before).output()).contains("Nothing to copy");
        assertThat(this.calls()).isEmpty();
    }

    @Test
    void aTargetThatHasTheChangeAndACopyThatWasOpenedAreLeftAlone() {
        this.line("v0.2.x");
        this.repository.git("tag", "v0.2.0", "origin/main");
        final String before = this.head();
        this.repository.commit("src/Fix.java", "class Fix { }\n");
        this.repository.git("update-ref", "refs/remotes/origin/main", "HEAD");
        this.repository.git("update-ref", "refs/remotes/origin/copy/release-v0.2.x-" + this.head().substring(0, 10),
                            "HEAD");

        final TinyRepository.Result result = this.copySince(before);

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output()).contains("`main`: has it already", "exists already");
        assertThat(this.calls()).isEmpty();
    }

}
