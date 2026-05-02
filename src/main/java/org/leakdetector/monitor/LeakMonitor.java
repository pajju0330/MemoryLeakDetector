package org.leakdetector.monitor;

import org.leakdetector.metrics.MetricsRegistry;
import org.leakdetector.report.LeakEvent;
import org.leakdetector.report.LeakReporter;
import org.leakdetector.report.LeakSummary;
import org.leakdetector.tracker.TrackedRef;
import org.leakdetector.tracker.TrackerRegistry;
import org.leakdetector.tracker.WeakTrackedReference;

import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class LeakMonitor implements Runnable{

    private final ReferenceQueueDrainer drainer;
    private final TrackerRegistry registry;
    private final long pollIntervalMs;
    private final long scanIntervalMs;
    private final LeakReporter reporter;
    private final MetricsRegistry metrics;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile ScheduledExecutorService executor;
    private volatile ScheduledFuture<?> pollTask;
    private volatile ScheduledFuture<?> scanTask;

    public LeakMonitor(
            ReferenceQueueDrainer drainer,
            TrackerRegistry registry,
            long pollIntervalMs,
            long scanIntervalMs,
            LeakReporter reporter,
            MetricsRegistry metrics
    ) {
        this.drainer = Objects.requireNonNull(drainer, "drainer");
        this.registry = Objects.requireNonNull(registry, "registry");
        this.pollIntervalMs = pollIntervalMs;
        this.scanIntervalMs = scanIntervalMs;
        this.reporter = Objects.requireNonNull(reporter, "reporter");
        this.metrics = Objects.requireNonNull(metrics, "metrics");
    }

    public void start(){
        if (!running.compareAndSet(false, true)) {
            return;
        }
        ScheduledExecutorService exec = Executors.newSingleThreadScheduledExecutor(new DaemonThreadFactory("leak-monitor"));
        executor = exec;
        pollTask = exec.scheduleWithFixedDelay(drainer::drain, 0, pollIntervalMs, TimeUnit.MILLISECONDS);
        scanTask = exec.scheduleWithFixedDelay(this::scanOnce, scanIntervalMs, scanIntervalMs, TimeUnit.MILLISECONDS);
    }

    public void stop() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        ScheduledExecutorService exec = executor;
        executor = null;
        ScheduledFuture<?> poll = pollTask;
        ScheduledFuture<?> scan = scanTask;
        pollTask = null;
        scanTask = null;
        if (poll != null) {
            poll.cancel(true);
        }
        if (scan != null) {
            scan.cancel(true);
        }
        if (exec != null) {
            exec.shutdownNow();
        }
    }

    @Override
    public void run(){
        // legacy no-op: scheduling is used in start()
    }

    private void scanOnce() {
        drainer.drain();
        long now = System.nanoTime();

        LeakSummary summary = registry.summarize(now);
        metrics.updateFromSummary(summary);
        reporter.reportSummary(summary);

        for (TrackedRef ref : registry.all()) {
            if (!ref.isSuspect(now)) {
                continue;
            }
            if (ref instanceof WeakTrackedReference<?> weak) {
                if (weak.firstSuspectAtNanos() == 0) {
                    weak.markSuspect(now);
                    metrics.incrementSuspects(1);
                    reporter.report(LeakEvent.suspect(ref, now));
                }
            } else {
                metrics.incrementSuspects(1);
                reporter.report(LeakEvent.suspect(ref, now));
            }
        }
    }

    private static final class DaemonThreadFactory implements ThreadFactory {
        private final String name;

        private DaemonThreadFactory(String name) {
            this.name = name;
        }

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, name);
            t.setDaemon(true);
            return t;
        }
    }
}
