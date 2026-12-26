/*
 * Takes the releases of a retired version out of AWS.
 *
 *     java scripts/release/RetireFromAws.java plan <releases> <environments>    lists the live versions that would go
 *     java scripts/release/RetireFromAws.java remove <releases> <environments>  takes them out of the environments
 *     java scripts/release/RetireFromAws.java images <releases> <repository>    deletes their images in ECR
 *
 * The releases are what "Retire.java releases" prints, and the environments are separated by spaces too. The first two
 * need what AwsEnvironment.java does, and the last one "aws", logged in to the account of the registry.
 */
import java.util.List;
import java.util.SortedMap;
import java.util.stream.Stream;

void main(final String[] args) {
    if(args.length != 3) {
        this.failWithTheUsage();
    }
    final List<ReleasedCommit> releases = Stream.of(args[1].split(" ")).map(ReleasedCommit::parse).toList();
    switch(args[0]) {
        case "plan" -> Stream.of(args[2].split(" ")).forEach(name -> this.takeOut(releases, name, false));
        case "remove" -> Stream.of(args[2].split(" ")).forEach(name -> this.takeOut(releases, name, true));
        case "images" -> this.deleteImages(releases, EcrRepository.parse(args[2]).name());
        default -> this.failWithTheUsage();
    }
}

void takeOut(final List<ReleasedCommit> releases, final String name, final boolean remove) {
    final AwsEnvironment environment = new AwsEnvironment(name);
    final SortedMap<String, ReleasedCommit> services = environment.running();
    final List<String> retired = services.keySet().stream()
            .filter(major -> releases.stream().map(ReleasedCommit::version).toList()
                                     .contains(services.get(major).version())).toList();
    retired.forEach(major -> IO.println("- " + name + " loses /" + major + ", which runs "
                                        + services.get(major).version()));
    if(remove && ! retired.isEmpty()) {
        retired.forEach(services::remove);
        environment.run(services);
    }
}

void deleteImages(final List<ReleasedCommit> releases, final String name) {
    final List<String> present = List.of(Commands.run(
            "aws", "ecr", "list-images", "--repository-name", name, "--query", "imageIds[].imageTag",
            "--output", "text").split("\\s+"));
    final List<String> images = releases.stream().map(ReleasedCommit::imageTag).filter(present::contains).toList();
    if(images.isEmpty()) {
        IO.println("- ECR has none of their images.");
        return;
    }
    // It succeeds even when it keeps an image: its answer says so.
    final String kept = Commands.run(Stream.concat(
            Stream.of("aws", "ecr", "batch-delete-image", "--repository-name", name,
                      "--query", "failures[].[imageId.imageTag, failureReason]", "--output", "text", "--image-ids"),
            images.stream().map(tag -> "imageTag=" + tag)).toArray(String[]::new));
    if(! kept.isEmpty() && ! kept.equals("None")) {
        Commands.fail("ECR kept:\n" + kept);
    }
    IO.println("- Deleted from ECR: " + String.join(", ", images));
}

void failWithTheUsage() {
    Commands.fail("Usage: java scripts/release/RetireFromAws.java plan|remove|images <releases> "
                  + "<environments or repository>");
}
