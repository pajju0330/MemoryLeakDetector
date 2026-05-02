package org.leakdetector.report.sinks;

import org.leakdetector.report.LeakEvent;
import org.leakdetector.report.LeakReporter;

import java.io.PrintWriter;
import java.util.Objects;

public final class JsonSink implements LeakReporter {
    private final PrintWriter out;

    public JsonSink(PrintWriter out) {
        this.out = Objects.requireNonNull(out, "out");
    }

    @Override
    public void report(LeakEvent e) {
        StringBuilder sb = new StringBuilder(256);
        sb.append('{');
        field(sb, "classification", e.classification().name()).append(',');
        field(sb, "id", e.id()).append(',');
        field(sb, "typeName", e.typeName()).append(',');
        field(sb, "label", e.label()).append(',');
        field(sb, "ageMs", e.ageMs()).append(',');
        field(sb, "suspectAfterMs", e.suspectAfterMs());
        sb.append('}');
        out.println(sb);
        out.flush();
    }

    private static StringBuilder field(StringBuilder sb, String name, String value) {
        sb.append('"').append(escape(name)).append('"').append(':');
        if (value == null) {
            sb.append("null");
        } else {
            sb.append('"').append(escape(value)).append('"');
        }
        return sb;
    }

    private static StringBuilder field(StringBuilder sb, String name, long value) {
        sb.append('"').append(escape(name)).append('"').append(':').append(value);
        return sb;
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
