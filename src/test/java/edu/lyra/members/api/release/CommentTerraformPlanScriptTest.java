package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/comment-terraform-plan.sh tells a pull request. */
@Tag("infra")
class CommentTerraformPlanScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "comment-terraform-plan.sh").toAbsolutePath();

    private TinyRepository repository;

    @BeforeEach
    void aPullRequestWithoutTheComment(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.repository.commands().add("gh", "");
    }

    @Test
    void theResourcesThatChangeAreListedWithoutTheirValues() {
        this.repository.write("stack.txt", "2 resources:\n  create auth0_role.admin\n");
        this.repository.write("users.txt", """
                  # auth0_user.parent will be updated in-place
                      name = "secret-name"
                Plan: 0 to add, 1 to change, 0 to destroy.
                """);

        final TinyRepository.Result result = this.comment("The Stack:stack.txt", "Users:users.txt",
                                                          "Settings:none.txt");

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(this.calls())
                .contains("-X POST repos/acme/api/issues/7/comments")
                .contains("changes the infrastructure", "create auth0_role.admin",
                          "auth0_user.parent will be updated", "Plan: 0 to add, 1 to change")
                .doesNotContain("secret-name", "**Settings**");
    }

    @Test
    void theCommentOfAnEarlierPlanIsReplaced() {
        this.aCommentIsThere();
        this.repository.write("stack.txt", "  delete auth0_role.admin\n");

        assertThat(this.comment("The Stack:stack.txt").status()).isZero();

        assertThat(this.calls()).contains("-X PATCH repos/acme/api/issues/comments/42", "delete auth0_role.admin")
                                .doesNotContain("-X POST");
    }

    // A move, an import or a new output changes no infrastructure.
    @Test
    void aPlanThatChangesNoInfrastructureGetsNoComment() {
        this.repository.write("stack.txt", "2 resources:\n");
        this.repository.write("users.txt", """
                  # auth0_user.a has moved to auth0_user.b
                  # auth0_user.c will be imported
                Changes to Outputs:
                """);

        assertThat(this.comment("The Stack:stack.txt", "Users:users.txt").status()).isZero();

        assertThat(this.calls()).doesNotContain("-X ");
    }

    @Test
    void theCommentGoesOnceAPlanChangesNothing() {
        this.aCommentIsThere();
        this.repository.write("users.txt", "No changes. Your infrastructure matches the configuration.\n");

        assertThat(this.comment("Users:users.txt").status()).isZero();

        assertThat(this.calls()).contains("-X DELETE repos/acme/api/issues/comments/42");
    }

    private void aCommentIsThere() {
        this.repository.commands().add("gh", "case \"$*\" in *--paginate*) echo 42 ;; esac");
    }

    private String calls() {
        return String.join("\n", this.repository.commands().calls());
    }

    private TinyRepository.Result comment(final String... plans) {
        final List<String> command = new ArrayList<>(List.of(
                "env", "GITHUB_REPOSITORY=acme/api", SCRIPT.toString(), "7",
                "https://run", "abc123"));
        command.addAll(List.of(plans));
        return this.repository.run(command);
    }

}
