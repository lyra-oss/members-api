package edu.lyra.members.api;

import java.io.IOException;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import okhttp3.Request;
import okhttp3.Response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The answers are compressed where the Lambda Web Adapter runs next to the application, which is on Lambda.
 */
@EnabledIfSystemProperty(named = "it.platform", matches = "lambda")
class CompressionIT
        extends BaseIT {

    @Test
    void compressesTheAnswerForACallerThatAcceptsIt()
            throws IOException {
        // Asked for by hand, or OkHttp decompresses the answer and takes the header away.
        final Request request = new Request.Builder()
                .url(BASE_URL + "/schools")
                .addHeader("Authorization", "Bearer " + this.getToken("school.admin@example.com"))
                .addHeader("Accept-Encoding", "gzip")
                .build();
        try(Response response = this.http.newCall(request).execute()) {
            assertEquals(200, response.code());
            assertEquals("gzip", response.header("Content-Encoding"));
            try(GZIPInputStream body = new GZIPInputStream(response.body().byteStream())) {
                assertTrue(this.json.readTree(body).has("page"));
            }
        }
    }

}
