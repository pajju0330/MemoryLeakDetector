package org.leakdetector.monitor;

import org.leakdetector.report.LeakEvent;
import org.leakdetector.report.LeakReporter;
import org.leakdetector.metrics.MetricsRegistry;
import org.leakdetector.tracker.TrackedRef;
import org.leakdetector.tracker.TrackerRegistry;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.util.concurrent.atomic.LongAdder;

public class ReferenceQueueDrainer {

    private final ReferenceQueue<Object> queue;
    private final TrackerRegistry registry;
    private final LeakReporter reporter;
    private final MetricsRegistry metrics;
    private final LongAdder totalCleared = new LongAdder();
    public ReferenceQueueDrainer(ReferenceQueue<Object> queue, TrackerRegistry registry){
        this(queue, registry, LeakReporter.noop(), new MetricsRegistry());
    }

    public ReferenceQueueDrainer(ReferenceQueue<Object> queue, TrackerRegistry registry, LeakReporter reporter, MetricsRegistry metrics){
        this.queue = queue;
        this.registry = registry;
        this.reporter = reporter;
        this.metrics = metrics;
    }

    public int drain(){
        int cleared = 0;

        Reference<? extends Object> ref;
        while ((ref = queue.poll()) != null) {
            if (!(ref instanceof TrackedRef tracked)) {
                continue;
            }
            registry.remove(tracked.id());
            metrics.incrementCleared();
            reporter.report(LeakEvent.cleared(tracked, System.nanoTime()));
            cleared++;
        }

        totalCleared.add(cleared);
        return cleared;
    }

    public long getTotalCleared(){
        return totalCleared.sum();
    }


}
