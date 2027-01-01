/*
 * Applies an environment's infrastructure as this commit describes it, and leaves running what it runs: what a change of
 * production goes through first, in staging.
 *
 *     java scripts/release/Rehearse.java <environment>
 *
 * It needs what AwsEnvironment.java does.
 */
import java.util.SortedMap;

void main(final String[] args) {
    if(args.length != 1) {
        Commands.fail("Usage: java scripts/release/Rehearse.java <environment>");
    }
    final AwsEnvironment environment = new AwsEnvironment(args[0]);
    final SortedMap<String, ReleasedCommit> services = environment.running();
    environment.run(services);
    services.keySet().forEach(environment::requireThatItAnswers);
    IO.println(args[0] + " answers with this commit's infrastructure: " + String.join(", ", services.keySet()));
}
