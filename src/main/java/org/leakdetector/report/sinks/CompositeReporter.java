package org.leakdetector.report.sinks;

import org.leakdetector.report.LeakEvent;
import org.leakdetector.report.LeakReporter;
import org.leakdetector.report.LeakSummary;

import java.util.List;

public final class CompositeReporter implements LeakReporter {
    private final List<LeakReporter> reporters;

    public CompositeReporter(List<LeakReporter> reporters) {
        this.reporters = reporters == null ? List.of() : List.copyOf(reporters);
    }

    @Override
    public void report(LeakEvent event) {
        for (LeakReporter r : reporters) {
            r.report(event);
        }
    }

    @Override
    public void reportSummary(LeakSummary summary) {
        for (LeakReporter r : reporters) {
            r.reportSummary(summary);
        }
    }
}
