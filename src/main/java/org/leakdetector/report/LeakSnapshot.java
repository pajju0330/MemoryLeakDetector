package org.leakdetector.report;

public class LeakSnapshot {
    private final long trackedTotal;
    private final long clearedTotal;
    private final long droppedTotal;
    private final long suspectsTotal;
    private final int pendingCount;
    private final long totalCleared;
    private final LeakSummary summary;

    public LeakSnapshot(
            long trackedTotal,
            long clearedTotal,
            long droppedTotal,
            long suspectsTotal,
            int pendingCount,
            long totalCleared,
            LeakSummary summary
    ) {
        this.trackedTotal = trackedTotal;
        this.clearedTotal = clearedTotal;
        this.droppedTotal = droppedTotal;
        this.suspectsTotal = suspectsTotal;
        this.pendingCount = pendingCount;
        this.totalCleared = totalCleared;
        this.summary = summary;
    }

    public int getPendingCount() {
        return pendingCount;
    }

    public long getTotalCleared() {
        return totalCleared;
    }

    public long getTrackedTotal() {
        return trackedTotal;
    }

    public long getClearedTotal() {
        return clearedTotal;
    }

    public long getDroppedTotal() {
        return droppedTotal;
    }

    public long getSuspectsTotal() {
        return suspectsTotal;
    }

    public LeakSummary getSummary() {
        return summary;
    }

    @Override
    public String toString() {
        return "LeakSnapshot{" +
                "tracked=" + trackedTotal +
                ", cleared=" + clearedTotal +
                ", dropped=" + droppedTotal +
                ", suspects=" + suspectsTotal +
                ", pending=" + pendingCount +
                '}';
    }
}
