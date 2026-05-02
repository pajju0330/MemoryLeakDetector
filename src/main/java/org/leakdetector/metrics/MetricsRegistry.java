package org.leakdetector.metrics;

import org.leakdetector.report.LeakSummary;
import org.leakdetector.tracker.TrackerRegistry;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.LongAdder;

public final class MetricsRegistry implements LeakDetectorMetrics {
    private final LongAdder tracked = new LongAdder();
    private final LongAdder cleared = new LongAdder();
    private final LongAdder dropped = new LongAdder();
    private final LongAdder suspects = new LongAdder();

    private volatile long oldestPendingMs;
    private volatile Map<String, Long> pendingByType = Map.of();

    public void incrementTracked() {
        tracked.increment();
    }

    public void incrementCleared() {
        cleared.increment();
    }

    public void incrementDropped() {
        dropped.increment();
    }

    public void incrementSuspects(long count) {
        if (count <= 0) {
            return;
        }
        suspects.add(count);
    }

    public void updateFromSummary(LeakSummary summary) {
        this.oldestPendingMs = summary.getOldestPendingMs();
        HashMap<String, Long> byType = new HashMap<>();
        for (Map.Entry<String, LeakSummary.PerType> e : summary.getByType().entrySet()) {
            byType.put(e.getKey(), e.getValue().pendingCount);
        }
        this.pendingByType = Map.copyOf(byType);
    }

    public LeakDetectorMetricsSnapshot snapshot(TrackerRegistry registry) {
        return new LeakDetectorMetricsSnapshot(
                trackedTotal(),
                clearedTotal(),
                droppedTotal(),
                suspectsTotal(),
                registry.size(),
                oldestPendingMs,
                pendingByType
        );
    }

    @Override
    public long trackedTotal() {
        return tracked.sum();
    }

    @Override
    public long clearedTotal() {
        return cleared.sum();
    }

    @Override
    public long droppedTotal() {
        return dropped.sum();
    }

    @Override
    public long suspectsTotal() {
        return suspects.sum();
    }
}
