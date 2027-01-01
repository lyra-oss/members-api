/*
 * Copies what a push added to a release branch, to main and to the newer release lines, in one pull request each.
 *
 *     java scripts/release/CopyFix.java <release branch> <before> <after>
 *
 * It leaves out a commit that only moves the version, and a commit that is a copy already. A copy keeps the version and
 * the SCM tag of its target. It fails, naming the targets, if a change does not merge or touches a workflow. It needs a
 * full clone, "gh" with a token that may write contents and actions, and GITHUB_REPOSITORY.
 */
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

static final Pattern LINE = Pattern.compile("(?:origin/)?release/v(\\d+)\\.(\\d+)\\.x");
static final Pattern ID   = Pattern.compile("[0-9a-f]{40}");
static final Pattern COPY = Pattern.compile("\\(copied from release/v\\d+\\.\\d+\\.x\\)( \\(#\\d+\\))?$");

void main(final String[] args)
        throws Exception {
    final Matcher source = LINE.matcher(args.length == 3 ? args[0] : "");
    // Commit ids only: git would take anything else that starts with a dash for an option.
    if(! source.matches() || ! ID.matcher(args[1]).matches() || ! ID.matcher(args[2]).matches()) {
        Commands.fail("Usage: java scripts/release/CopyFix.java <release branch> <before> <after>");
    }
    final List<String> fixes = new ArrayList<>();
    for(final String commit : Commands.git("rev-list", "--reverse", args[1] + ".." + args[2]).lines().toList()) {
        if(! COPY.matcher(GitFix.subject(commit)).find() && ! GitFix.movesOnlyTheVersion(commit)) {
            fixes.add(commit);
        }
    }
    if(fixes.isEmpty()) {
        IO.println("Nothing to copy: the push only moved the version, or brought copies.");
        return;
    }
    final String title = GitFix.subject(fixes.getFirst()).replaceFirst(" \\(#\\d+\\)$", "")
                         + " (copied from " + args[0] + ")";
    final StringBuilder body = new StringBuilder("Copies what a push to `" + args[0] + "` added:\n\n");
    for(final String fix : fixes) {
        body.append("- ").append(fix).append(' ').append(GitFix.subject(fix)).append('\n');
    }
    body.append("\nKeep the end of the title: it stops this change from being copied again.");
    boolean failed = false;
    for(final String target : this.targets(source)) {
        final String branch = "copy/" + target.replace('/', '-') + "-" + args[2].substring(0, 10);
        failed |= ! this.copy(fixes, target, branch, title, body.toString());
    }
    if(failed) {
        System.exit(1);
    }
}

// main, and each newer release line that still has a release: retirement removes the tags of a version.
List<String> targets(final Matcher source) {
    final List<String> targets = new ArrayList<>(List.of("main"));
    final int major = Integer.parseInt(source.group(1));
    final int minor = Integer.parseInt(source.group(2));
    final String refs  = Commands.git("for-each-ref", "--format=%(refname:short)", "refs/remotes/origin/release");
    for(final String ref : refs.lines().toList()) {
        final Matcher line = LINE.matcher(ref);
        if(line.matches()) {
            final int otherMajor = Integer.parseInt(line.group(1));
            final int otherMinor = Integer.parseInt(line.group(2));
            if((otherMajor > major || otherMajor == major && otherMinor > minor)
               && ! Commands.git("tag", "--list", "v" + otherMajor + "." + otherMinor + ".*").isEmpty()) {
                targets.add(ref.substring("origin/".length()));
            }
        }
    }
    return targets;
}

boolean copy(final List<String> fixes, final String target, final String branch, final String title, final String body)
        throws Exception {
    if(! Commands.git("for-each-ref", "refs/remotes/origin/" + branch).isEmpty()) {
        IO.println("- `" + target + "`: `" + branch + "` exists already.");
        return true;
    }
    final String tip = "origin/" + target;
    try {
        final String result = GitFix.onto(tip, fixes);
        final String changed = Commands.git("diff", "--name-only", tip, result);
        if(changed.isEmpty()) {
            IO.println("- `" + target + "`: has it already.");
        } else if(changed.lines().anyMatch(file -> file.startsWith(".github/workflows/"))) {
            IO.println("- `" + target + "`: **copy by hand**, the change touches a workflow.");
            return false;
        } else {
            GitHubCopy.push(tip, result, branch, title + "\n\n" + body);
            GitHub.askForPullRequest(branch, target, title, body);
            IO.println("- `" + target + "`: copied to `" + branch + "`. *Open a pull request* opens its pull request.");
        }
        return true;
    } catch(final IllegalStateException e) {
        IO.println("- `" + target + "`: **copy by hand**.\n\n```\n" + e.getMessage() + "\n```");
        return false;
    }
}
