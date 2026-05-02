package org.leakdetector.report.sinks;

import org.leakdetector.report.LeakEvent;
import org.leakdetector.report.LeakReporter;

import java.util.Objects;
import java.util.function.Consumer;

public final class CallbackSink implements LeakReporter {
    private final Consumer<LeakEvent> consumer;

    public CallbackSink(Consumer<LeakEvent> consumer) {
        this.consumer = Objects.requireNonNull(consumer, "consumer");
    }

    @Override
    public void report(LeakEvent event) {
        consumer.accept(event);
    }
}
