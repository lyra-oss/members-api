package edu.lyra.members.api;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/** The requests of one caller to the application under test. */
final class ApiSession {

    // A request that hangs fails the test instead of the whole run.
    private static final Duration PATIENCE = Duration.ofSeconds(30);

    private final HttpClient http = HttpClient.newHttpClient();
    private final String     baseUrl;
    private final String     token;

    ApiSession(final String baseUrl, final String token) {
        this.baseUrl = baseUrl;
        this.token   = token;
    }

    /** Creates something, and returns its id. */
    String create(final String path, final String body) {
        final var response = this.send("POST", path, body);
        assertThat(response.statusCode()).as(path + ' ' + response.body()).isEqualTo(201);
        final String location = response.headers().firstValue("Location").orElseThrow();
        return location.substring(location.lastIndexOf('/') + 1);
    }

    void change(final String method, final String path, final String body) {
        final var response = this.send(method, path, body);
        assertThat(response.statusCode()).as(path + ' ' + response.body()).isEqualTo(204);
    }

    String read(final String path) {
        final var response = this.send("GET", path, null);
        assertThat(response.statusCode()).as(path + ' ' + response.body()).isEqualTo(200);
        return response.body();
    }

    int statusOf(final String path) {
        return this.send("GET", path, null).statusCode();
    }

    private HttpResponse<String> send(final String method, final String path, final String body) {
        final var request = HttpRequest.newBuilder(URI.create(this.baseUrl + path))
                                       .timeout(PATIENCE)
                                       .header("Authorization", "Bearer " + this.token)
                                       .header("Content-Type", "application/json")
                                       .method(method, body == null
                                               ? HttpRequest.BodyPublishers.noBody()
                                               : HttpRequest.BodyPublishers.ofString(body))
                                       .build();
        try {
            return this.http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch(final IOException failed) {
            throw new UncheckedIOException(method + ' ' + path + " got no answer", failed);
        } catch(final InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrupted);
        }
    }

}
