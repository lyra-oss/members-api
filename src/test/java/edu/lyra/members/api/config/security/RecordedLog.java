package edu.lyra.members.api.config.security;

import java.util.List;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.slf4j.LoggerFactory;

/** What one class writes to the log while a test runs. */
public final class RecordedLog
        implements BeforeEachCallback, AfterEachCallback {

    private final Logger                      logger;
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    private RecordedLog(final Class<?> writer) {
        this.logger = (Logger) LoggerFactory.getLogger(writer);
    }

    /** The changes of roles and the deletions. */
    public static RecordedLog ofSecurityEvents() {
        return new RecordedLog(SecurityEvents.class);
    }

    static RecordedLog of(final Class<?> writer) {
        return new RecordedLog(writer);
    }

    public List<String> messages() {
        return this.appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }

    @Override
    public void beforeEach(final ExtensionContext context) {
        this.appender.list.clear();
        this.appender.start();
        this.logger.addAppender(this.appender);
    }

    @Override
    public void afterEach(final ExtensionContext context) {
        this.logger.detachAppender(this.appender);
    }

}
