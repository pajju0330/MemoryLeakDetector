package org.leakdetector.tracker;

import org.leakdetector.core.LeakKey;

public sealed interface TrackedRef permits WeakTrackedReference, SoftTrackedReference {
    long id();

    long createdAtNanos();

    long suspectAfterMs();

    LeakKey key();

    StackTraceElement[] stackTrace();

    default long ageMs(long nowNanos) {
        return (nowNanos - createdAtNanos()) / 1_000_000L;
    }

    default boolean isSuspect(long nowNanos) {
        return ageMs(nowNanos) >= suspectAfterMs();
    }
}
