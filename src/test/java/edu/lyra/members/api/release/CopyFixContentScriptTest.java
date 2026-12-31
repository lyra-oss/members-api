package edu.lyra.members.api.release;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** What a copy of scripts/release/CopyFix.java holds, and when it leaves the copying to a person. */
class CopyFixContentScriptTest extends CopyFixScriptFixture {

    @Test
    void aCopyKeepsTheVersionOfItsTarget() {
        final String before = this.head();
        this.repository.commit("pom.xml", POM.formatted("0.1.2-SNAPSHOT", "All members"));

        final TinyRepository.Result result = this.copySince(before);

        assertThat(result.status()).as(result.output()).isZero();
        final String expected = POM.formatted("0.2.0-SNAPSHOT", "All members");
        assertThat(this.calls()).contains(
                Base64.getEncoder().encodeToString(expected.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void aConflictIsLeftToAPersonAndTheOtherTargetsStillGetTheirCopy() {
        this.line("v0.2.x");
        this.repository.git("tag", "v0.2.0", "origin/main");
        this.repository.git("checkout", "--quiet", "main");
        this.repository.commit("src/Fix.java", "class Fix { int main; }\n");
        this.repository.git("update-ref", "refs/remotes/origin/main", "main");
        this.repository.git("checkout", "--quiet", "release/v0.1.x");
        final String before = this.head();
        this.repository.commit("src/Fix.java", "class Fix { int fixed; }\n");

        final TinyRepository.Result result = this.copySince(before);

        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).contains("`main`: **copy by hand**");
        assertThat(this.pullRequests()).singleElement().asString().contains("inputs[base]=release/v0.2.x");
    }

    @Test
    void aChangeToAWorkflowIsLeftToAPerson() {
        final String before = this.head();
        this.repository.commit(".github/workflows/ci.yml", "name: CI\n");

        final TinyRepository.Result result = this.copySince(before);

        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).contains("the change touches a workflow");
        assertThat(this.calls()).isEmpty();
    }

    @Test
    void aDeletedFileIsDeletedByTheCopy() {
        final String before = this.head();
        this.repository.git("rm", "--quiet", "src/Fix.java");
        this.repository.git("commit", "--quiet", "--message", "fix: drop it");

        final TinyRepository.Result result = this.copySince(before);

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(this.calls()).anySatisfy(
                call -> assertThat(call).contains("tree[][path]=src/Fix.java", "-F tree[][sha]=null"));
    }

}
