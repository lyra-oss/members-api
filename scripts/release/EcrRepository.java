/* The repository of the images in ECR: "<account>.dkr.ecr.<Region>.amazonaws.com/<name>". */
import java.util.regex.Pattern;

record EcrRepository(String url) {

    // Checked whole: "docker" and "aws" would take something else for an option, a file or another registry.
    private static final Pattern URL =
            Pattern.compile("\\d{12}\\.dkr\\.ecr\\.[a-z0-9-]+\\.amazonaws\\.com/[a-z0-9][a-z0-9._/-]*");

    static EcrRepository parse(final String url) {
        return URL.matcher(url).matches() ? new EcrRepository(url)
                                          : Commands.fail("\"" + url + "\" is no repository in ECR");
    }

    // Without its registry.
    String name() {
        return this.url.substring(this.url.indexOf('/') + 1);
    }

    String image(final ReleasedCommit release) {
        return this.url + ":" + release.imageTag();
    }

}
