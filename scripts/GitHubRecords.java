/* The calls to GitHub that scripts/Retire.java lists and deletes with, through "gh". */
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class GitHubRecords {

    private GitHubRecords() {}

    // One row of a list: its id, its digest or tag, and its tags or the digests of its files.
    record Row(String id, String name, List<String> others) {}

    // Asked first, so that a deletion that is refused fails and is not taken for "there is none".
    static void removeAttestations(
            final String owner,
            final String repository,
            final String digest
    )
            throws Exception {
        final String count;
        try {
            count = GitHubBranch.run("gh", "api", repository + "/attestations/" + digest + "?per_page=1",
                                     "--jq", ".attestations | length");
        } catch(final IllegalStateException e) {
            if(e.getMessage().contains("\"404\"")) {
                return;
            }
            throw e;
        }
        if(! count.equals("0")) {
            delete("orgs/" + owner + "/attestations/digest/" + digest);
        }
    }

    static void delete(final String path)
            throws Exception {
        GitHubBranch.run("gh", "api", "--method", "DELETE", path);
    }

    static List<Row> rows(
            final String path,
            final String filter
    )
            throws Exception {
        final List<Row> rows = new ArrayList<>();
        for(final String line : GitHubBranch.run("gh", "api", "--paginate", path, "--jq", filter).lines().toList()) {
            final String[] columns = line.split("\t", -1);
            final List<String> others = columns.length > 2 && ! columns[2].isEmpty()
                                        ? Arrays.asList(columns[2].split(" ")) : List.of();
            rows.add(new Row(columns[0], columns[1], others));
        }
        return rows;
    }

}
