package edu.lyra.members.api.config.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// The claim is a contract between the Auth0 Action and the application, so the Action runs here, as Auth0 runs it.
@Tag("infra")
class SchoolClaimActionTest {

    // Absolute, so that no command is looked up on the PATH; the shebang of the script picks the interpreter.
    private static final Path RUN    = Path.of("src", "test", "resources", "auth0", "run-credentials-exchange.js")
                                           .toAbsolutePath();
    private static final Path ACTION = Path.of("infra", "auth0", "modules", "tenant", "actions",
                                               "credentials-exchange.js").toAbsolutePath();

    private static String claimsFor(final String metadata)
            throws IOException, InterruptedException {
        final Process node = new ProcessBuilder(RUN.toString(), ACTION.toString(), metadata)
                .redirectErrorStream(true).start();
        final String  out  = new String(node.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, node.waitFor(), out);
        return out;
    }

    @Test
    void namesTheSchoolAsTheApplicationReadsIt()
            throws IOException, InterruptedException {
        assertEquals(TokenClaims.SCHOOL + "=a-school", claimsFor("{\"school\": \"a-school\"}"));
    }

    @Test
    void addsNothingToTheTokenOfAnApplicationWithNoSchool()
            throws IOException, InterruptedException {
        assertEquals("", claimsFor("{}"));
    }
}
