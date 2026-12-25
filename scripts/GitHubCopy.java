/* A pull request on GitHub with one commit that holds what a local commit changes against its base. */
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

final class GitHubCopy {

    private GitHubCopy() {}

    // Through GitHub's API with no author, so that GitHub signs the commit. It needs "gh" with a token of the release
    // app.
    static void open(
            final String from,
            final String result,
            final String branch,
            final String base,
            final String title,
            final String body
    )
            throws Exception {
        final String repository = GitHubBranch.repository();
        final String parent = GitHubBranch.run("git", "rev-parse", from + "^{commit}");
        final String commit = post(repository + "/git/commits", "-f", "message=" + title + "\n\n" + body,
                                   "-f", "tree=" + tree(repository, from, result), "-f", "parents[]=" + parent);
        post(repository + "/git/refs", "-f", "ref=refs/heads/" + branch, "-f", "sha=" + commit);
        post(repository + "/pulls", "-f", "title=" + title, "-f", "head=" + branch, "-f", "base=" + base,
             "-f", "body=" + body);
    }

    private static String tree(
            final String repository,
            final String from,
            final String result
    )
            throws Exception {
        final List<String> fields = new ArrayList<>(List.of(
                "-f", "base_tree=" + GitHubBranch.run("git", "rev-parse", from + "^{tree}")));
        // ":<old mode> <new mode> <old id> <new id> <status>", then the path, each ended by a zero byte.
        final String[] changes = new String(
                GitHubBranch.read(Map.of(), "git", "diff-tree", "-r", "-z", "--no-renames", from, result),
                StandardCharsets.UTF_8).split("\0");
        for(int i = 0; i + 1 < changes.length; i += 2) {
            final String[] change = changes[i].substring(1).split(" ");
            final boolean deleted = change[4].equals("D");
            fields.addAll(List.of("-f", "tree[][path]=" + changes[i + 1],
                                  "-f", "tree[][mode]=" + change[deleted ? 0 : 1],
                                  "-f", "tree[][type]=blob",
                                  deleted ? "-F" : "-f",
                                  "tree[][sha]=" + (deleted ? "null" : blob(repository, change[3]))));
        }
        return post(repository + "/git/trees", fields.toArray(String[]::new));
    }

    // Sent from a file: an argument of a command has a size limit.
    private static String blob(
            final String repository,
            final String id
    )
            throws Exception {
        final Path content = Files.createTempFile("blob", ".base64");
        Files.write(content, Base64.getEncoder().encode(GitHubBranch.read(Map.of(), "git", "cat-file", "blob", id)));
        return post(repository + "/git/blobs", "-f", "encoding=base64", "-F", "content=@" + content);
    }

    private static String post(
            final String path,
            final String... fields
    )
            throws Exception {
        final List<String> command = new ArrayList<>(List.of("gh", "api", path, "--jq", ".sha // .number"));
        command.addAll(List.of(fields));
        return GitHubBranch.run(command.toArray(String[]::new));
    }

}
