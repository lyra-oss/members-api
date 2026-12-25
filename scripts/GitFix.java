/* The git side of scripts/CopyFix.java: what a commit changes apart from the version, and merging it onto a branch. */
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

final class GitFix {

    private GitFix() {}

    // A local commit that holds the target with the fixes on it. A conflict ends it with an exception.
    static String onto(final String tip, final List<String> fixes)
            throws Exception {
        String result = tip;
        for(final String fix : fixes) {
            result = commit(GitHubBranch.git("merge-tree", "--write-tree", "--merge-base=" + fix + "^", result,
                                             atItsParentsVersion(fix)), result);
        }
        return result;
    }

    static boolean movesOnlyTheVersion(final String commit)
            throws Exception {
        return GitHubBranch.git("diff", "--name-only", commit + "^", commit).equals("pom.xml")
               && pom(commit + "^").differsOnlyInVersionFrom(pom(commit));
    }

    // The commit, with the version and the SCM tag that its parent had: what is left is the fix.
    private static String atItsParentsVersion(final String commit)
            throws Exception {
        final ReleasePom before = pom(commit + "^");
        final ReleasePom after  = pom(commit);
        if(before.version().equals(after.version()) && before.scmTag().equals(after.scmTag())) {
            return commit;
        }
        final Path directory = Files.createTempDirectory("copy");
        final Path pom       = Files.writeString(directory.resolve("pom.xml"), xml(commit)
                .replace("<version>" + after.version() + "</version>", "<version>" + before.version() + "</version>")
                .replace("<tag>" + after.scmTag() + "</tag>", "<tag>" + before.scmTag() + "</tag>"));
        final Map<String, String> index = Map.of("GIT_INDEX_FILE", directory.resolve("index").toString());
        final String blob = GitHubBranch.git("hash-object", "-w", "--no-filters", pom.toString());
        GitHubBranch.read(index, "git", "read-tree", commit);
        GitHubBranch.read(index, "git", "update-index", "--cacheinfo", "100644," + blob + ",pom.xml");
        final byte[] tree = GitHubBranch.read(index, "git", "write-tree");
        return commit(new String(tree, StandardCharsets.UTF_8).strip(), commit + "^");
    }

    // Only here to merge with: it is not what is sent to GitHub.
    private static String commit(final String tree, final String parent)
            throws Exception {
        return GitHubBranch.git("-c", "user.name=copy", "-c", "user.email=copy@localhost",
                                "commit-tree", tree, "-p", parent, "-m", "copy");
    }

    static String subject(final String commit)
            throws Exception {
        return GitHubBranch.git("log", "-1", "--format=%s", commit);
    }

    private static ReleasePom pom(final String commit)
            throws Exception {
        return new ReleasePom(xml(commit));
    }

    private static String xml(final String commit)
            throws Exception {
        return new String(GitHubBranch.read(Map.of(), "git", "cat-file", "blob", commit + ":pom.xml"),
                          StandardCharsets.UTF_8);
    }

}
