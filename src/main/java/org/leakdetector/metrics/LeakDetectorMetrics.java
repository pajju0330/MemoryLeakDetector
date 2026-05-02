package org.leakdetector.metrics;

public interface LeakDetectorMetrics {
    long trackedTotal();

    long clearedTotal();

    long droppedTotal();

    long suspectsTotal();
}
