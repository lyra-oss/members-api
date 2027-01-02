package edu.lyra.members.api.config.web;

import java.io.IOException;
import java.io.Writer;
import java.util.Locale;

import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ErrorReportValve;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

/**
 * Answers what no controller sees, because Tomcat (a URI that is too long) or Spring Security's firewall refuses it
 * first, as a problem like any other. Tomcat's own answer is a web page.
 *
 * @author Esteban Cristóbal Rodríguez
 */
class ProblemReportValve
        extends ErrorReportValve {

    private static final String PROBLEM = "{\"title\":\"%s\",\"status\":%d}";

    @Override
    protected void report(final Request request, final Response response, final Throwable throwable) {
        final HttpStatus status = HttpStatus.resolve(response.getStatus());
        if(status == null || ! status.isError() || response.getContentWritten() > 0 || ! response.setErrorReported()) {
            return;
        }
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        try {
            final Writer writer = response.getReporter();
            if(writer != null) {
                writer.write(String.format(Locale.ROOT, PROBLEM, status.getReasonPhrase(), status.value()));
                response.finishResponse();
            }
        } catch(final IOException ex) {
            this.container.getLogger().debug("The client did not wait for the error " + status.value(), ex);
        }
    }

}
