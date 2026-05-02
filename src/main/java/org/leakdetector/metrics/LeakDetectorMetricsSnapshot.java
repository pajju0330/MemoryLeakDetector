package org.leakdetector.metrics;

import java.util.Map;

public record LeakDetectorMetricsSnapshot(
        long trackedTotal,
        long clearedTotal,
        long droppedTotal,
        long suspectsTotal,
        long pendingCurrent,
        long oldestPendingMs,
        Map<String, Long> pendingByType
) {}
