package org.leakdetector.core;

import java.util.Map;
import java.util.Set;

public class LeakDetectorConfig {
    public enum ReferenceStrength {
        WEAK,
        SOFT
    }

    public final boolean enabled;
    public final long pollIntervalMs;
    public final long scanIntervalMs;
    public final long suspectAfterMs;
    public final boolean captureStackTrace;
    public final int maxTrackedObjects;
    public final double samplingRate;
    public final Set<String> includePackagePrefixes;
    public final Set<String> excludePackagePrefixes;
    public final Map<String, Long> suspectAfterByTypeMs;
    public final Map<String, Long> suspectAfterByLabelMs;
    public final ReferenceStrength referenceStrength;
    public final boolean jmxEnabled;

    public LeakDetectorConfig(
            boolean enabled,
            long pollIntervalMs,
            long scanIntervalMs,
            long suspectAfterMs,
            boolean captureStackTrace,
            int maxTrackedObjects,
            double samplingRate,
            Set<String> includePackagePrefixes,
            Set<String> excludePackagePrefixes,
            Map<String, Long> suspectAfterByTypeMs,
            Map<String, Long> suspectAfterByLabelMs,
            ReferenceStrength referenceStrength,
            boolean jmxEnabled
    ) {
        this.enabled = enabled;
        this.pollIntervalMs = pollIntervalMs;
        this.scanIntervalMs = scanIntervalMs;
        this.suspectAfterMs = suspectAfterMs;
        this.captureStackTrace = captureStackTrace;
        this.maxTrackedObjects = maxTrackedObjects;
        this.samplingRate = samplingRate;
        this.includePackagePrefixes = includePackagePrefixes;
        this.excludePackagePrefixes = excludePackagePrefixes;
        this.suspectAfterByTypeMs = suspectAfterByTypeMs;
        this.suspectAfterByLabelMs = suspectAfterByLabelMs;
        this.referenceStrength = referenceStrength;
        this.jmxEnabled = jmxEnabled;
    }

    public static LeakDetectorConfig defaultConfig() {
        return new LeakDetectorConfig(
                true,
                50,
                500,
                2000,
                false,
                100_000,
                1.0,
                Set.of(),
                Set.of(),
                Map.of(),
                Map.of(),
                ReferenceStrength.WEAK,
                false
        );
    }
}
