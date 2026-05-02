package org.leakdetector.core;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class LeakRules {

    private final Set<String> includePrefixes;
    private final Set<String> excludePrefixes;
    private final Map<String, Long> thresholdByTypeMs;
    private final Map<String, Long> thresholdByLabelMs;
    private final double samplingRate;

    public LeakRules(Set<String> includePrefixes,
                     Set<String> excludePrefixes,
                     Map<String, Long> thresholdByTypeMs,
                     Map<String, Long> thresholdByLabelMs,
                     double samplingRate) {
        this.includePrefixes = includePrefixes;
        this.excludePrefixes = excludePrefixes;
        this.thresholdByTypeMs = thresholdByTypeMs;
        this.thresholdByLabelMs = thresholdByLabelMs;
        this.samplingRate = samplingRate;
    }

    public static LeakRules fromConfig(LeakDetectorConfig config) {
        return new LeakRules(
                config.includePackagePrefixes,
                config.excludePackagePrefixes,
                config.suspectAfterByTypeMs,
                config.suspectAfterByLabelMs,
                config.samplingRate
        );
    }

    public boolean shouldTrack(LeakKey key) {
        String t = key.getTypeName();

        if (!includePrefixes.isEmpty() && includePrefixes.stream().noneMatch(t::startsWith)) {
            return false;
        }
        if (excludePrefixes.stream().anyMatch(t::startsWith)) {
            return false;
        }
        if (samplingRate < 1.0) {
            if (ThreadLocalRandom.current().nextDouble() > samplingRate) return false;
        }
        return true;
    }

    public long thresholdMs(LeakKey key, long defaultMs) {
        String label = key.getLabel();
        if (label != null) {
            Long byLabel = thresholdByLabelMs.get(label);
            if (byLabel != null) {
                return byLabel;
            }
        }
        Long byType = thresholdByTypeMs.get(key.getTypeName());
        return byType == null ? defaultMs : byType;
    }
}
