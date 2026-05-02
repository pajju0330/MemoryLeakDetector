import org.leakdetector.core.LeakDetector;
import org.leakdetector.core.LeakDetectorConfig;
import org.leakdetector.examples.MemoryPressure;
import org.leakdetector.report.sinks.LoggingSink;

import java.time.Duration;

public final class WeakVsSoftExample {
    public static void main(String[] args) throws Exception {
        run("weak", LeakDetectorConfig.ReferenceStrength.WEAK);
        run("soft", LeakDetectorConfig.ReferenceStrength.SOFT);
    }

    private static void run(String name, LeakDetectorConfig.ReferenceStrength strength) throws Exception {
        LeakDetectorConfig config = new LeakDetectorConfig(
                true,
                10,
                100,
                500,
                false,
                50_000,
                1.0,
                java.util.Set.of(),
                java.util.Set.of(),
                java.util.Map.of(),
                java.util.Map.of(),
                strength,
                false
        );

        LeakDetector detector = new LeakDetector(config, LoggingSink.forName("example." + name));

            Object o = new Object();
            detector.track(o, name);
            o = null;

            for (int i = 0; i < 10; i++) {
                MemoryPressure.applyPressure(32, 256);
                System.gc();
                detector.drainQueue();
                System.out.println(name + " pending=" + detector.metricsSnapshot().pendingCurrent());
                Thread.sleep(100);
            }
        detector.close();
    }
}
