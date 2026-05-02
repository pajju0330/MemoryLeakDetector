package org.leakdetector.core;

import org.leakdetector.metrics.LeakDetectorMetrics;
import org.leakdetector.metrics.LeakDetectorMetricsSnapshot;
import org.leakdetector.metrics.MetricsRegistry;
import org.leakdetector.metrics.jmx.JmxMetricsBridge;
import org.leakdetector.monitor.LeakMonitor;
import org.leakdetector.monitor.ReferenceQueueDrainer;
import org.leakdetector.report.LeakSnapshot;
import org.leakdetector.report.LeakEvent;
import org.leakdetector.report.LeakReporter;
import org.leakdetector.report.LeakSummary;
import org.leakdetector.report.sinks.LoggingSink;
import org.leakdetector.tracker.TrackerRegistry;
import org.leakdetector.tracker.SoftTrackedReference;
import org.leakdetector.tracker.TrackedRef;
import org.leakdetector.tracker.WeakTrackedReference;

import java.lang.ref.ReferenceQueue;
import java.util.Objects;

public class LeakDetector {
    private final LeakDetectorConfig config;
    private final LeakReporter reporter;
    private final LeakRules rules;
    private final ReferenceQueue<Object> queue = new ReferenceQueue<>();
    private final MetricsRegistry metrics = new MetricsRegistry();
    private final TrackerRegistry registry;
    private final ReferenceQueueDrainer referenceQueueDrainer;
    private final LeakMonitor monitor;
    private final JmxMetricsBridge jmx;

    public LeakDetector() {
        this(LeakDetectorConfig.defaultConfig(), LoggingSink.forName("leakdetector"));
    }

    public LeakDetector(LeakDetectorConfig config) {
        this(config, LoggingSink.forName("leakdetector"));
    }

    public LeakDetector(LeakDetectorConfig config, LeakReporter reporter) {
        this.config = Objects.requireNonNull(config, "config");
        this.reporter = Objects.requireNonNull(reporter, "reporter");
        this.rules = LeakRules.fromConfig(config);
        this.registry = new TrackerRegistry(config.maxTrackedObjects);
        this.referenceQueueDrainer = new ReferenceQueueDrainer(queue, registry, reporter, metrics);
        this.monitor = new LeakMonitor(
                referenceQueueDrainer,
                registry,
                config.pollIntervalMs,
                config.scanIntervalMs,
                reporter,
                metrics
        );
        this.jmx = config.jmxEnabled ? new JmxMetricsBridge("default", metrics, registry) : null;

        if (config.enabled) {
            start();
        }
    }

    public LeakDetectorMetrics metrics() {
        return metrics;
    }

    public LeakDetectorMetricsSnapshot metricsSnapshot() {
        return metrics.snapshot(registry);
    }

    public void start() {
        monitor.start();
    }

    public void stop() {
        monitor.stop();
    }

    public void close() {
        stop();
        if (jmx != null) {
            jmx.close();
        }
    }

    public void track(Object obj){
        track(obj, LeakKey.of(obj, "default"));
    }

    public void track(Object obj, String label){
        track(obj, LeakKey.of(obj, label));
    }

    public void track(Object obj, LeakKey key){
        Objects.requireNonNull(obj, "obj");
        Objects.requireNonNull(key, "key");
        if (!config.enabled) {
            return;
        }
        if (!rules.shouldTrack(key)) {
            return;
        }

        long nowNanos = System.nanoTime();
        long thresholdMs = rules.thresholdMs(key, config.suspectAfterMs);
        long id = registry.getNextId();

        StackTraceElement[] stack = config.captureStackTrace ? Thread.currentThread().getStackTrace() : null;
        TrackedRef ref = switch (config.referenceStrength) {
            case WEAK -> new WeakTrackedReference<>(obj, queue, id, key, nowNanos, thresholdMs, stack);
            case SOFT -> new SoftTrackedReference<>(obj, queue, id, key, nowNanos, thresholdMs, stack);
        };

        boolean added = registry.add(ref);
        if (!added) {
            metrics.incrementDropped();
            reporter.report(LeakEvent.dropped(ref, nowNanos));
            return;
        }

        metrics.incrementTracked();
        reporter.report(LeakEvent.tracked(ref, nowNanos));
    }

    public int pendingCount(){
        referenceQueueDrainer.drain();
        return registry.size();
    }

    public LeakSnapshot snapshot(){
        referenceQueueDrainer.drain();
        long nowNanos = System.nanoTime();
        LeakSummary summary = registry.summarize(nowNanos);
        metrics.updateFromSummary(summary);
        reporter.reportSummary(summary);
        return new LeakSnapshot(
                metrics.trackedTotal(),
                metrics.clearedTotal(),
                metrics.droppedTotal(),
                metrics.suspectsTotal(),
                registry.size(),
                referenceQueueDrainer.getTotalCleared(),
                summary
        );
    }

    public int drainQueue() {
        return referenceQueueDrainer.drain();
    }

}
