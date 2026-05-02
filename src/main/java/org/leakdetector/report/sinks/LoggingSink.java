package org.leakdetector.report.sinks;

import org.leakdetector.report.LeakClassification;
import org.leakdetector.report.LeakEvent;
import org.leakdetector.report.LeakReporter;
import org.leakdetector.report.LeakSummary;

import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class LoggingSink implements LeakReporter {
    private final Logger logger;

    public LoggingSink(Logger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public static LoggingSink forName(String name) {
        return new LoggingSink(Logger.getLogger(name));
    }

    @Override
    public void report(LeakEvent event) {
        Level level = event.classification() == LeakClassification.SUSPECT ? Level.WARNING : Level.FINE;
        logger.log(level, () -> event.classification() + " id=" + event.id()
                + " type=" + event.typeName()
                + " label=" + event.label()
                + " ageMs=" + event.ageMs());
    }

    @Override
    public void reportSummary(LeakSummary summary) {
        logger.log(Level.FINER, () -> "summary pending=" + summary.getPendingCurrent() + " suspects=" + summary.getTotalSuspects());
    }
}
