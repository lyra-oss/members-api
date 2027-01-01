package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/**
 * A fake HCP Terraform for the Stack of the environments: an old configuration (c1) and a newer one (c2) for what was
 * applied before, and the one that the script uploads (c3).
 */
abstract class AwsStackFixture {

    private static final Path SCRIPT = Path.of("scripts", "aws-stack.sh").toAbsolutePath();

    private TinyRepository repository;

    @BeforeEach
    void anUploadThatWorks(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.repository.commands().add("sleep", "");
        this.repository.commands().add("terraform", """
                case "$*" in
                  *'configuration upload'*) echo '{"data": {"configuration_id": "c3"}}' ;;
                  *approve-all-plans*) touch "$(dirname "$0")/approved" ;;
                esac""");
    }

    /**
     * What there is to read.
     *
     * @param old    how the run of the old configuration ended
     * @param newer  how the run of the newer one ended, which has outputs of its own
     * @param change what the uploaded one does to a function of "v0"
     */
    void hcpHas(final String old, final String newer, final String change) {
        // A group's summary is another resource, with an ID of its own: only a group's ID lists its runs.
        this.repository.commands().write("groups", """
                {"data": [{"id": "gNs", "attributes": {"name": "staging_default"}},
                          {"id": "gNp", "attributes": {"name": "production_default"}}]}""");
        this.repository.commands().write("plan", """
                {"resource_instances": [{"address": "component.environment.module.service[\\"v0\\"].aws_lambda_function.a",
                                         "change": {"actions": ["%s"]}}]}""".formatted(change));
        this.repository.commands().add("curl", """
                here=$(dirname "$0"); for url; do :; done
                case "$url" in */c1/*) n=1 ;; */c2/*) n=2 ;; *) n=3 ;; esac
                status=pending-operator; [ ! -e "$here/approved" ] || status=succeeded
                outputs() { echo '{"outputs": {"endpoint": {"change": {"after": "https://'$1'.example"}}}}'; }
                run() { echo '{"data": [{"id": "'$1'", "attributes": {"status": "'$2'", "created-at": "1"}}]}'; }
                [ ! -e "$here/broken" ] || case "$url" in *"$(cat "$here/broken")"*) exit 22 ;; esac
                case "$url" in
                  *organizations/acme/stacks?*) echo '{"data": [{"id": "st1", "attributes":
                                                                  {"name": "members-api"}}]}' ;;
                  *stack-configuration-summaries?*) echo '{"data": [
                    {"attributes": {"sequence-number": 1}, "relationships": {"stack-configuration": {"data":
                     {"id": "c1"}}}},
                    {"attributes": {"sequence-number": 2}, "relationships": {"stack-configuration": {"data":
                     {"id": "c2"}}}}]}' ;;
                  *stack-configurations/c?/stack-deployment-groups) sed "s/gN/g$n/g" "$here/groups" ;;
                  *stack-deployment-groups/g1?/stack-deployment-runs) run r1 %s ;;
                  *stack-deployment-groups/g2?/stack-deployment-runs) run r2 %s ;;
                  *stack-deployment-groups/g3s/stack-deployment-runs) run r3s $status ;;
                  *stack-deployment-groups/g3p/stack-deployment-runs) run r3p pending ;;
                  *stack-deployment-steps/s1/artifacts*) outputs old ;;
                  *stack-deployment-steps/s2/artifacts*) outputs newer ;;
                  *stack-deployment-steps/s3/artifacts*) cat "$here/plan" ;;
                  *stack-deployment-runs/r1/stack-deployment-steps) echo '{"data": [{"id": "s1", "attributes":
                                                                     {"operation-type": "apply"}}]}' ;;
                  *stack-deployment-runs/r2/stack-deployment-steps) echo '{"data": [{"id": "s2", "attributes":
                                                                     {"operation-type": "plan"}}]}' ;;
                  *stack-deployment-runs/r3s/stack-deployment-steps) echo '{"data": [{"id": "s3", "attributes":
                                                  {"operation-type": "plan", "status": "pending-operator"}}]}' ;;
                  *stack-configurations/c3) echo '{"data": {"attributes": {"status": "completed"}}}' ;;
                  *stack-deployment-runs/r3s) echo '{"data": {"attributes": {"status": "'$status'"},
                              "relationships": {"stack-deployment-group": {"data": {"id": "g3s"}}}}}' ;;
                  *) exit 9 ;;
                esac""".formatted(old, newer));
    }

    /** HCP refuses every request whose URL says this. */
    void hcpRefuses(final String url) {
        this.repository.commands().write("broken", url);
    }

    TinyRepository.Result stack(final String... arguments) {
        return this.repository.run(Stream.concat(
                Stream.of("env", "TF_CLOUD_ORGANIZATION=acme", "TF_CLOUD_PROJECT=api",
                          "TF_TOKEN_app_terraform_io=token", SCRIPT.toString()),
                Stream.of(arguments)).toList());
    }

    /** What was run that says this. */
    List<String> calls(final String text) {
        return this.repository.commands().calls().stream().filter(call -> call.contains(text)).toList();
    }

}
