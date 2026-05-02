package org.leakdetector.tracker;

import org.leakdetector.report.LeakSummary;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class TrackerRegistry {
    private final ConcurrentHashMap<Long, TrackedRef> activeReferenceTrackingMap = new ConcurrentHashMap<>();
    private final AtomicLong idGen = new AtomicLong();
    private final int maxTrackedObjects;

    public TrackerRegistry() {
        this(100_000);
    }

    public TrackerRegistry(int maxTrackedObjects) {
        this.maxTrackedObjects = maxTrackedObjects;
    }

    public long getNextId(){
        return idGen.incrementAndGet();
    }

    public boolean add(TrackedRef ref){
        if (activeReferenceTrackingMap.size() >= maxTrackedObjects) {
            return false;
        }
        activeReferenceTrackingMap.put(ref.id(), ref);
        return true;
    }

    public void remove(long id){
        activeReferenceTrackingMap.remove(id);
    }

    public int size() {
        return activeReferenceTrackingMap.size();
    }

    public Iterable<TrackedRef> all(){
        return activeReferenceTrackingMap.values();
    }

    public LeakSummary summarize(long nowNanos) {
        Map<String, Bucket> buckets = new HashMap<>();
        long oldestPendingMs = 0;

        for (TrackedRef ref : activeReferenceTrackingMap.values()) {
            long ageMs = ref.ageMs(nowNanos);
            oldestPendingMs = Math.max(oldestPendingMs, ageMs);

            Bucket bucket = buckets.computeIfAbsent(ref.key().getTypeName(), ignored -> new Bucket());
            bucket.pending++;
            bucket.oldestPendingMs = Math.max(bucket.oldestPendingMs, ageMs);
            if (ref.isSuspect(nowNanos)) {
                bucket.suspects++;
            }
            String label = ref.key().getLabel();
            if (label != null && !label.isBlank()) {
                bucket.labels.add(label);
            }
        }

        Map<String, LeakSummary.PerType> byType = new HashMap<>();
        long totalSuspects = 0;
        for (Map.Entry<String, Bucket> e : buckets.entrySet()) {
            Bucket b = e.getValue();
            totalSuspects += b.suspects;
            LeakSummary.PerType p = new LeakSummary.PerType();
            p.pendingCount = b.pending;
            p.suspectCount = b.suspects;
            p.oldestPendingMs = b.oldestPendingMs;
            p.topLabels = topLabels(b.labels);
            byType.put(e.getKey(), p);
        }

        return new LeakSummary(activeReferenceTrackingMap.size(), totalSuspects, oldestPendingMs, byType);
    }

    private static List<String> topLabels(List<String> labels) {
        if (labels.isEmpty()) {
            return List.of();
        }
        Map<String, Integer> counts = new HashMap<>();
        for (String label : labels) {
            counts.merge(label, 1, Integer::sum);
        }
        ArrayList<Map.Entry<String, Integer>> entries = new ArrayList<>(counts.entrySet());
        entries.sort(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()));
        ArrayList<String> top = new ArrayList<>(Math.min(3, entries.size()));
        for (int i = 0; i < entries.size() && i < 3; i++) {
            top.add(entries.get(i).getKey());
        }
        return top;
    }

    private static final class Bucket {
        long pending;
        long suspects;
        long oldestPendingMs;
        final List<String> labels = new ArrayList<>();
    }
}
