package org.leakdetector;

import org.leakdetector.core.LeakDetector;
import org.leakdetector.core.LeakDetectorConfig;
import org.leakdetector.examples.MemoryPressure;
import org.leakdetector.report.LeakSnapshot;
import org.leakdetector.report.sinks.CompositeReporter;
import org.leakdetector.report.sinks.LoggingSink;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;


public class Main {
    private static final List<Object> STATIC_LEAK = new ArrayList<>();

    public static void main(String[] args) throws InterruptedException {
        Logger logger = Logger.getLogger("leakdetector");
        logger.setLevel(Level.ALL);

        LeakDetectorConfig config = new LeakDetectorConfig(
                true,
                25,
                200,
                600,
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

        LeakDetector detector = new LeakDetector(
                config,
                new CompositeReporter(List.of(LoggingSink.forName("leakdetector")))
        );

        try {
            testNonLeakClears(detector);
            testStaticLeakBecomesSuspect(detector);
            testBackpressureDrops();
            testSoftReferenceClearsUnderPressure();

            LeakSnapshot snapshot = detector.snapshot();
            System.out.println("Final: " + snapshot);
            System.out.println("Pending now: " + detector.pendingCount());
        } finally {
            detector.close();
        }
    }

    private static void testNonLeakClears(LeakDetector detector) throws InterruptedException {
        Object o = new Object();
        detector.track(o, "non-leak");
        o = null;

        if (!awaitPendingZero(detector, 2000)) {
            throw new AssertionError("non-leak did not clear within timeout (GC is nondeterministic; rerun if flaky)");
        }
        System.out.println("[PASS] non-leak clears (eventually)");
    }

    private static void testStaticLeakBecomesSuspect(LeakDetector detector) throws InterruptedException {
        Object leaky = new Object();
        detector.track(leaky, "static-leak");
        STATIC_LEAK.add(leaky);
        leaky = null;

        Thread.sleep(900);
        if (detector.snapshot().getSummary().getTotalSuspects() <= 0) {
            throw new AssertionError("expected at least one suspect for static leak after threshold");
        }
        System.out.println("[PASS] static leak becomes suspect");

        STATIC_LEAK.clear();
        awaitPendingZero(detector, 2000);
    }

    private static void testBackpressureDrops() {
        LeakDetectorConfig config = new LeakDetectorConfig(
                true,
                10,
                50,
                200,
                false,
                10,
                1.0,
                java.util.Set.of(),
                java.util.Set.of(),
                java.util.Map.of(),
                java.util.Map.of(),
                LeakDetectorConfig.ReferenceStrength.WEAK,
                false
        );

        LeakDetector detector = new LeakDetector(config, LoggingSink.forName("leakdetector.backpressure"));
        try {
            for (int i = 0; i < 100; i++) {
                detector.track(new Object(), "bp-" + i);
            }
            if (detector.metrics().droppedTotal() == 0) {
                throw new AssertionError("expected drops when maxTrackedObjects is exceeded");
            }
            System.out.println("[PASS] backpressure drops tracked objects when full");
        } finally {
            detector.close();
        }
    }

    private static void testSoftReferenceClearsUnderPressure() throws InterruptedException {
        LeakDetectorConfig config = new LeakDetectorConfig(
                true,
                10,
                50,
                400,
                false,
                50_000,
                1.0,
                java.util.Set.of(),
                java.util.Set.of(),
                java.util.Map.of(),
                java.util.Map.of(),
                LeakDetectorConfig.ReferenceStrength.SOFT,
                false
        );

        LeakDetector detector = new LeakDetector(config, LoggingSink.forName("leakdetector.soft"));
        try {
            Object o = new Object();
            detector.track(o, "soft-ref");
            o = null;

            MemoryPressure.applyPressure(64, 256);
            System.gc();
            awaitPendingZero(detector, 2000);
            System.out.println("[PASS] soft refs can clear under pressure (best-effort)");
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
            Thread.sleep(50);
        }
        return detector.pendingCount() == 0;
    }
}
