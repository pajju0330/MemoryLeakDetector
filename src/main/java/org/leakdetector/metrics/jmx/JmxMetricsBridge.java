package org.leakdetector.metrics.jmx;

import org.leakdetector.metrics.MetricsRegistry;
import org.leakdetector.tracker.TrackerRegistry;

import javax.management.InstanceAlreadyExistsException;
import javax.management.MBeanRegistrationException;
import javax.management.MBeanServer;
import javax.management.MalformedObjectNameException;
import javax.management.NotCompliantMBeanException;
import javax.management.ObjectName;
import java.lang.management.ManagementFactory;
import java.util.Objects;

public final class JmxMetricsBridge implements AutoCloseable {
    private final MBeanServer server;
    private final ObjectName objectName;

    public JmxMetricsBridge(String name, MetricsRegistry metrics, TrackerRegistry registry) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(metrics, "metrics");
        Objects.requireNonNull(registry, "registry");
        this.server = ManagementFactory.getPlatformMBeanServer();
        this.objectName = objectName(name);
        register(metrics, registry);
    }

    private void register(MetricsRegistry metrics, TrackerRegistry registry) {
        LeakDetectorMetricsMBean mbean = new LeakDetectorMetricsMBean() {
            @Override
            public long getTrackedTotal() {
                return metrics.trackedTotal();
            }

            @Override
            public long getClearedTotal() {
                return metrics.clearedTotal();
            }

            @Override
            public long getDroppedTotal() {
                return metrics.droppedTotal();
            }

            @Override
            public long getSuspectsTotal() {
                return metrics.suspectsTotal();
            }

            @Override
            public long getPendingCurrent() {
                return registry.size();
            }

            @Override
            public long getOldestPendingMs() {
                return metrics.snapshot(registry).oldestPendingMs();
            }
        };

        try {
            server.registerMBean(mbean, objectName);
        } catch (InstanceAlreadyExistsException ignored) {
        } catch (MBeanRegistrationException | NotCompliantMBeanException e) {
            throw new IllegalStateException("failed to register LeakDetector JMX mbean: " + objectName, e);
        }
    }

    private static ObjectName objectName(String name) {
        try {
            return new ObjectName("org.leakdetector:type=LeakDetector,name=" + ObjectName.quote(name));
        } catch (MalformedObjectNameException e) {
            throw new IllegalArgumentException("invalid JMX name: " + name, e);
        }
    }

    @Override
    public void close() {
        try {
            if (server.isRegistered(objectName)) {
                server.unregisterMBean(objectName);
            }
        } catch (Exception ignored) {
        }
    }
}
