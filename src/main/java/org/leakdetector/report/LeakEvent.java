package org.leakdetector.report;

import org.leakdetector.tracker.TrackedRef;

import java.util.Arrays;
import java.util.Objects;

public record LeakEvent(
        LeakClassification classification,
        long id,
        String typeName,
        String label,
        long createdAtNanos,
        long observedAtNanos,
        long ageMs,
        long suspectAfterMs,
        StackTraceElement[] stackTrace
) {
    public LeakEvent {
        Objects.requireNonNull(classification, "classification");
        Objects.requireNonNull(typeName, "typeName");
        stackTrace = stackTrace == null ? null : Arrays.copyOf(stackTrace, stackTrace.length);
    }

    public static LeakEvent tracked(TrackedRef ref, long nowNanos) {
        return from(ref, LeakClassification.TRACKED, nowNanos);
    }

    public static LeakEvent cleared(TrackedRef ref, long nowNanos) {
        return from(ref, LeakClassification.CLEARED, nowNanos);
    }

    public static LeakEvent suspect(TrackedRef ref, long nowNanos) {
        return from(ref, LeakClassification.SUSPECT, nowNanos);
    }

    public static LeakEvent dropped(TrackedRef ref, long nowNanos) {
        return from(ref, LeakClassification.DROPPED, nowNanos);
    }

    private static LeakEvent from(TrackedRef ref, LeakClassification classification, long nowNanos) {
        long ageMs = (nowNanos - ref.createdAtNanos()) / 1_000_000L;
        return new LeakEvent(
                classification,
                ref.id(),
                ref.key().getTypeName(),
                ref.key().getLabel(),
                ref.createdAtNanos(),
                nowNanos,
                ageMs,
                ref.suspectAfterMs(),
                ref.stackTrace()
        );
    }
}
