package org.leakdetector.metrics.jmx;

public interface LeakDetectorMetricsMBean {
    long getTrackedTotal();

    long getClearedTotal();

    long getDroppedTotal();

    long getSuspectsTotal();

    long getPendingCurrent();

    long getOldestPendingMs();
}
