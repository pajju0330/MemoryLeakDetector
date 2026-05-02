package org.leakdetector;

import org.junit.jupiter.api.Test;
import org.leakdetector.core.LeakDetector;
import org.leakdetector.core.LeakDetectorConfig;
import org.leakdetector.examples.MemoryPressure;
import org.leakdetector.report.sinks.CallbackSink;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertTrue;

public final class LeakDetectorTest {
    @Test
    void nonLeakEventuallyClears() throws Exception {
        LeakDetectorConfig config = new LeakDetectorConfig(
                true,
                10,
                50,
                200,
                false,
                50_000,
                1.0,
                java.util.Set.of(),
                java.util.Set.of(),
                java.util.Map.of(),
                java.util.Map.of(),
                LeakDetectorConfig.ReferenceStrength.WEAK,
                false
        );

        List<String> events = new CopyOnWriteArrayList<>();
        LeakDetector detector = new LeakDetector(config, new CallbackSink(e -> events.add(e.classification().name())));
        try {
            Object o = new Object();
            detector.track(o, "non-leak");
            o = null;
            assertTrue(awaitPendingZero(detector, 3000), "object should clear within timeout");
        } finally {
            detector.close();
        }

        assertTrue(events.contains("TRACKED"));
        assertTrue(events.contains("CLEARED"));
    }

    @Test
    void staticLeakStaysPendingInitially() throws Exception {
        LeakDetectorConfig config = new LeakDetectorConfig(
                true,
                10,
                50,
                150,
                false,
                50_000,
                1.0,
                java.util.Set.of(),
                java.util.Set.of(),
                java.util.Map.of(),
                java.util.Map.of(),
                LeakDetectorConfig.ReferenceStrength.WEAK,
                false
        );

        List<Object> leak = new ArrayList<>();
        LeakDetector detector = new LeakDetector(config, new CallbackSink(e -> {}));
        try {
            Object o = new Object();
            detector.track(o, "leak");
            leak.add(o);
            o = null;

            Thread.sleep(300);
            assertTrue(detector.pendingCount() > 0, "static-retained object should stay pending");
            leak.clear();
        } finally {
            detector.close();
        }
    }

    private static boolean awaitPendingZero(LeakDetector detector, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            MemoryPressure.applyPressure(16, 128);
            System.gc();
            detector.drainQueue();
            if (detector.pendingCount() == 0) {
                return true;
            }
            Thread.sleep(25);
        }
        return detector.pendingCount() == 0;
    }
}

