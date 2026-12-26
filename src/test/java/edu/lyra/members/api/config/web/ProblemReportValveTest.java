package edu.lyra.members.api.config.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;

import org.apache.catalina.Container;
import org.apache.catalina.connector.Response;
import org.apache.juli.logging.Log;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProblemReportValveTest {

    private final ProblemReportValve valve = new ProblemReportValve();
    private final StringWriter       body  = new StringWriter();

    @Mock
    private Response response;

    @BeforeEach
    void aRequestThatTomcatRefused()
            throws IOException {
        when(this.response.getStatus()).thenReturn(414);
        when(this.response.setErrorReported()).thenReturn(true);
        when(this.response.getReporter()).thenReturn(new PrintWriter(this.body));
    }

    @Test
    void theClientGetsAProblem()
            throws IOException {
        this.valve.report(null, this.response, null);
        assertThat(this.body).hasToString("{\"title\":\"URI Too Long\",\"status\":414}");
        verify(this.response).setContentType("application/problem+json");
        verify(this.response).finishResponse();
    }

    @ParameterizedTest
    @ValueSource(ints = { 200, 302, 999 })
    void whatIsNotAnErrorStaysAsItIs(final int status) {
        when(this.response.getStatus()).thenReturn(status);
        this.thenNothingIsWritten();
    }

    private void thenNothingIsWritten() {
        this.valve.report(null, this.response, null);
        assertThat(this.body.toString()).isEmpty();
        verify(this.response, never()).setContentType("application/problem+json");
    }

    @Test
    void theAnswerOfTheApplicationStaysAsItIs() {
        when(this.response.getContentWritten()).thenReturn(1L);
        this.thenNothingIsWritten();
        verify(this.response, never()).setErrorReported();
    }

    @Test
    void anErrorIsReportedOnce() {
        when(this.response.setErrorReported()).thenReturn(false);
        this.thenNothingIsWritten();
    }

    @Test
    void aResponseThatCanNotBeWrittenIsLeftAlone()
            throws IOException {
        when(this.response.getReporter()).thenReturn(null);
        this.valve.report(null, this.response, null);
        verify(this.response, never()).finishResponse();
    }

    @Test
    void aClientThatLeftIsNotAFailure(@Mock final Container container, @Mock final Log log)
            throws IOException {
        final IOException gone = new IOException("Broken pipe");
        when(this.response.getReporter()).thenThrow(gone);
        when(container.getLogger()).thenReturn(log);
        this.valve.setContainer(container);
        this.valve.report(null, this.response, null);
        verify(log).debug(contains("414"), same(gone));
    }

}
