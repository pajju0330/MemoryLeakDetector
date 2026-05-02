package org.leakdetector.examples;

import java.util.ArrayList;
import java.util.List;

public final class MemoryPressure {
    private MemoryPressure() {}

    public static void applyPressure(int megabytes, int chunkKilobytes) {
        int totalBytes = Math.max(0, megabytes) * 1024 * 1024;
        int chunkBytes = Math.max(1, chunkKilobytes) * 1024;

        List<byte[]> allocations = new ArrayList<>();
        int allocated = 0;
        try {
            while (allocated < totalBytes) {
                int next = Math.min(chunkBytes, totalBytes - allocated);
                allocations.add(new byte[next]);
                allocated += next;
            }
        } catch (OutOfMemoryError ignored) {
            // Best-effort: the goal is to encourage GC, not to crash the JVM.
        } finally {
            allocations.clear();
        }
    }
}
