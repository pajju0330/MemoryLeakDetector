package org.leakdetector.tracker;

import org.leakdetector.core.LeakKey;

import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.Arrays;

public final class WeakTrackedReference<T> extends WeakReference<T> implements TrackedRef {
    private final long id;
    private final long createdAtNanos;
    private final long suspectAfterMs;
    private final LeakKey key;
    private final StackTraceElement[] stackTrace;

    private volatile long firstSuspectAtNanos;
    private volatile int suspectCount;

    public WeakTrackedReference(
            T referent,
            ReferenceQueue<? super T> queue,
            long id,
            LeakKey key,
            long createdAtNanos,
            long suspectAfterMs,
            StackTraceElement[] stackTrace
    ) {
        super(referent, queue);
        this.id = id;
        this.key = key;
        this.createdAtNanos = createdAtNanos;
        this.suspectAfterMs = suspectAfterMs;
        this.stackTrace = stackTrace == null ? null : Arrays.copyOf(stackTrace, stackTrace.length);
    }

    @Override
    public long id() {
        return id;
    }

    @Override
    public long createdAtNanos() {
        return createdAtNanos;
    }

    @Override
    public long suspectAfterMs() {
        return suspectAfterMs;
    }

    @Override
    public LeakKey key() {
        return key;
    }

    @Override
    public StackTraceElement[] stackTrace() {
        return stackTrace;
    }

    public long firstSuspectAtNanos() {
        return firstSuspectAtNanos;
    }

    public int suspectCount() {
        return suspectCount;
    }

    public void markSuspect(long nowNanos) {
        if (firstSuspectAtNanos == 0) {
            firstSuspectAtNanos = nowNanos;
        }
        suspectCount++;
    }
}
