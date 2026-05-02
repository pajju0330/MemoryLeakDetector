import org.leakdetector.core.LeakDetector;
import org.leakdetector.core.LeakDetectorConfig;
import org.leakdetector.examples.MemoryPressure;
import org.leakdetector.report.sinks.LoggingSink;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public final class StaticLeakExample {
    private static final List<Object> LEAK = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        LeakDetectorConfig config = new LeakDetectorConfig(
                true,
                25,
                200,
                Duration.ofSeconds(1).toMillis(),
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

        LeakDetector detector = new LeakDetector(config, LoggingSink.forName("example.static"));

            Object leaky = new Object();
            detector.track(leaky, "static-retained");
            LEAK.add(leaky);
            leaky = null;

            for (int i = 0; i < 10; i++) {
                MemoryPressure.applyPressure(16, 128);
                System.gc();
                Thread.sleep(200);
                System.out.println(detector.snapshot().getSummary());
            }

            LEAK.clear();
            Thread.sleep(500);
            System.out.println("After clearing leak: " + detector.snapshot().getSummary());
        detector.close();
    }
}
