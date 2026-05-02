package org.leakdetector.report;

public interface LeakReporter {
    void report(LeakEvent event);

    default void reportSummary(LeakSummary summary) {}

    static LeakReporter noop() {
        return e -> {};
    }
}
