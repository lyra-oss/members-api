package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/auth0-stack.sh does with the answers of HCP Terraform, above all when it gets none that it can use. */
@Tag("infra")
@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class Auth0StackScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "auth0-stack.sh").toAbsolutePath();
    private static final String CHANGE = """
            {"resource_instances": [{"address": "auth0_role.admin", "change": {"actions": ["create"]}},
                                    {"address": "auth0_role.parent", "change": {"actions": ["no-op"]}}]}""";

    private TinyRepository repository;

    @BeforeEach
    void anUploadThatWorks(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.repository.commands().add("sleep", "");
        this.repository.commands().add("terraform", """
                case "$*" in
                  *'configuration upload'*) echo '{"data": {"configuration_id": "c1"}}' ;;
                  *approve-all-plans*) touch "$(dirname "$0")/approved" ;;
                esac""");
    }

    @Test
    void aPlanSaysWhatItChanges() {
        this.hcpAnswers("completed", "running");
        final TinyRepository.Result result = this.stack("plan");
        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output()).contains("2 resources:", "create auth0_role.admin").doesNotContain("role.parent");
    }

    @Test
    void anApplyApprovesWhatWaitsForItAndEndsWhenItSucceeds() {
        this.hcpAnswers("completed", "pending-operator");
        final TinyRepository.Result result = this.stack("apply");
        assertThat(result.status()).as(result.output()).isZero();
        assertThat(result.output()).contains("Run r1 succeeded after 1 round(s).");
        assertThat(this.repository.commands().calls()).filteredOn(call -> call.contains("approve-all-plans"))
                                                      .singleElement().asString().contains("-deployment-group-id=g1");
    }

    @ParameterizedTest
    @ValueSource(strings = {"plan", "apply"})
    void aRefusedTokenEndsIt(final String action) {
        this.repository.commands().add("curl", "echo 'returned error: 401' >&2; exit 22");
        assertThat(this.stack(action)).returns(22, TinyRepository.Result::status)
                                      .extracting(TinyRepository.Result::output).asString().contains("401");
    }

    @ParameterizedTest
    @ValueSource(strings = {"plan", "apply"})
    void anUploadThatFailsEndsItAndSaysWhy(final String action) {
        this.repository.commands().add("terraform", """
                case "$*" in *'configuration upload'*) echo '{"error": "unauthorized"}'; exit 1 ;; esac""");
        assertThat(this.stack(action)).returns(1, TinyRepository.Result::status)
                                      .extracting(TinyRepository.Result::output).asString().contains("unauthorized");
    }

    @ParameterizedTest
    @ValueSource(strings = {"plan", "apply"})
    void anInvalidConfigurationIsAFailure(final String action) {
        this.hcpAnswers("failed", "running");
        assertThat(this.stack(action)).returns(1, TinyRepository.Result::status)
                                      .extracting(TinyRepository.Result::output).asString().contains("is not valid");
    }

    @Test
    void aRunThatFailsIsAFailure() {
        this.hcpAnswers("completed", "failed");
        final TinyRepository.Result result = this.stack("apply");
        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).contains("The run r1 ended as failed.");
    }

    private TinyRepository.Result stack(final String action) {
        return this.repository.run(List.of("env", "TF_CLOUD_ORGANIZATION=acme", "TF_CLOUD_PROJECT=api",
                                           "TF_TOKEN_app_terraform_io=token", SCRIPT.toString(), action));
    }

    /** One deployment, whose run has this status until its plan is approved. */
    private void hcpAnswers(final String configuration, final String run) {
        this.repository.commands().write("change", CHANGE);
        this.repository.commands().add("curl", """
                here=$(dirname "$0"); run=%2$s; step=%2$s
                [ "$run" != running ] || step=completed
                [ ! -e "$here/approved" ] || run=succeeded
                case "$*" in
                  *artifacts*) cat "$here/change" ;;
                  *stack-deployment-steps) echo '{"data": [{"id": "s1", "attributes":
                                                 {"operation-type": "plan", "status": "'$step'"}}]}' ;;
                  *stack-deployment-groups) echo '{"data": [{"id": "g1"}]}' ;;
                  *stack-deployment-runs) echo '{"data": [{"id": "r1", "attributes": {"created-at": "2026"}}]}' ;;
                  *stack-configurations/c1) echo '{"data": {"attributes": {"status": "%1$s"}}}' ;;
                  *stack-deployment-runs/r1) echo '{"data": {"attributes": {"status": "'$run'"}, "relationships":
                                                  {"stack-deployment-group": {"data": {"id": "g1"}}}}}' ;;
                esac""".formatted(configuration, run));
    }

}
