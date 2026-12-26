/* What GitHub holds of the releases, as scripts/Retire.java lists it, and the deletion of attestations. */
import java.util.List;
import java.util.function.Function;

final class GitHubRecords {

    private GitHubRecords() {}

    record Image(String id, String digest, List<String> tags) {}

    // "files" are the digests of what it carries.
    record Release(String id, String tag, List<String> files) {}

    // "versions" is the path of the package's versions.
    static List<Image> images(final String versions) {
        return list(versions, ".[] | [.id, .name, (.metadata.container.tags | join(\" \"))] | @tsv",
                    columns -> new Image(columns[0], columns[1], words(columns[2])));
    }

    static List<Release> releases() {
        return list(GitHub.repository() + "/releases",
                    ".[] | [.id, .tag_name, ([.assets[].digest // empty] | join(\" \"))] | @tsv",
                    columns -> new Release(columns[0], columns[1], words(columns[2])));
    }

    // Asked first, so that a deletion that is refused fails and is not taken for "there is none".
    static void deleteAttestations(final String digest) {
        final String count;
        try {
            count = GitHub.api(GitHub.repository() + "/attestations/" + digest + "?per_page=1",
                               "--jq", ".attestations | length");
        } catch(final IllegalStateException e) {
            if(e.getMessage().contains("\"404\"")) {
                return;
            }
            throw e;
        }
        if(! count.equals("0")) {
            GitHub.delete("orgs/" + GitHub.owner() + "/attestations/digest/" + digest);
        }
    }

    // One row for each record, its columns divided by tabs. The last one may be empty, and stripped from the last row.
    private static <T> List<T> list(
            final String path,
            final String filter,
            final Function<String[], T> record
    ) {
        return GitHub.api("--paginate", path + "?per_page=100", "--jq", filter).lines()
                     .map(row -> record.apply((row + "\t").split("\t", 4))).toList();
    }

    private static List<String> words(final String column) {
        return column.isEmpty() ? List.of() : List.of(column.split(" "));
    }

}
