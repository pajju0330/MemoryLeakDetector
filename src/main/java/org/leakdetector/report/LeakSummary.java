package org.leakdetector.report;

import java.util.List;
import java.util.Map;

public class LeakSummary {

    public static class PerType {
        public long pendingCount;
        public long suspectCount;
        public long oldestPendingMs;
        public List<String> topLabels;
    }

    private final long pendingCurrent;
    private final long totalSuspects;
    private final long oldestPendingMs;
    private final Map<String, PerType> byType;

    public LeakSummary(long pendingCurrent, long totalSuspects, long oldestPendingMs, Map<String, PerType> byType) {
        this.pendingCurrent = pendingCurrent;
        this.totalSuspects = totalSuspects;
        this.oldestPendingMs = oldestPendingMs;
        this.byType = byType;
    }

    public Map<String, PerType> getByType() { return byType; }

    public long getPendingCurrent() {
        return pendingCurrent;
    }

    public long getTotalSuspects() {
        return totalSuspects;
    }

    public long getOldestPendingMs() {
        return oldestPendingMs;
    }
}
