# MemoryLeakDetector — Architecture & Working

This project is a **pluggable memory leak detection library for Java** based on **reachability tracking**:

- You **track** objects that you *expect* to become unreachable.
- The detector stores a **WeakReference** (or **SoftReference**) to each tracked object.
- When the GC clears the referent, the JVM enqueues that reference into a **ReferenceQueue**.
- Anything that remains “tracked but not cleared” past a configurable threshold is flagged as a **leak suspect** (heuristic).

Important constraint (from the JVM model): the library **cannot** reliably tell *who* is holding a leaking object without agents/profilers/heap dumps. It can only infer “still strongly reachable”.

---

## 1) High-level architecture

The code is organized into a few clear areas under `src/main/java/org/leakdetector/`:

- `core/` — public API + configuration + rule evaluation
- `tracker/` — reference wrappers + registry of active tracked references
- `monitor/` — background polling + suspect scanning
- `report/` — structured events + summaries + sinks/reporters
- `metrics/` — counters/gauges + optional JMX bridge (Phase 4)
- `examples/` — test helpers (Phase 4 memory pressure)

“Examples” in the repository root:

- `example/StaticLeakExample.java`
- `example/WeakVsSoftExample.java`

Manual test runner / demo:

- `src/main/java/org/leakdetector/Main.java`

Unit tests:

- `src/test/java/org/leakdetector/LeakDetectorTest.java`

---

## 2) Core data flow (what happens at runtime)

### 2.1 Track-time path (application thread)

When your code calls:

```java
detector.track(obj, "label");
```

the detector does the following:

1. **Apply rules** (`core/LeakRules`):
   - include/exclude package prefixes
   - sampling rate
   - per-type/per-label threshold overrides
2. **Create a tracked reference** (`tracker/WeakTrackedReference` or `tracker/SoftTrackedReference`):
   - stores stable metadata only (id, timestamps, `LeakKey`, optional stack trace)
   - stores no strong reference to the tracked object (the referent is only weak/soft)
3. **Insert into registry** (`tracker/TrackerRegistry`):
   - concurrent map keyed by id
   - optional backpressure using `maxTrackedObjects`
4. **Emit event + update metrics**:
   - `report/LeakEvent` with classification `TRACKED` (or `DROPPED` if registry is full)
   - metrics counters incremented in `metrics/MetricsRegistry`

### 2.2 GC + queue path (JVM + monitor thread)

When the JVM GC decides an object is unreachable:

1. The `WeakReference` / `SoftReference` referent is cleared.
2. The reference object is enqueued into the `ReferenceQueue`.

The detector reads that queue via `monitor/ReferenceQueueDrainer`:

1. poll() loop drains all queued refs
2. remove each ref from `TrackerRegistry`
3. emit `CLEARED` events and increment cleared counters

### 2.3 Suspect scanning path (monitor thread)

If an object remains pending (tracked but not cleared) for “too long”, the detector flags it.

The monitor periodically:

1. drains the queue
2. builds an aggregated summary (`TrackerRegistry.summarize(now)`)
3. reports summary (`LeakReporter.reportSummary`)
4. iterates active tracked refs and emits `SUSPECT` events for anything older than its threshold

This is a **heuristic**:

- It reduces false negatives (you get warnings for suspicious retention).
- It cannot eliminate false positives (GC nondeterminism and legitimate long-lived objects).

---

## 3) Main components (what each class does)

### 3.1 Public API (core)

**`core/LeakDetector`**

- The facade your app uses: `track(...)`, `pendingCount()`, `snapshot()`, `metricsSnapshot()`.
- Owns:
  - `ReferenceQueue<Object>`
  - `TrackerRegistry`
  - `ReferenceQueueDrainer`
  - `LeakMonitor`
  - `LeakRules`
  - `MetricsRegistry`
  - optional JMX bridge

**`core/LeakDetectorConfig`**

Central configuration (Phase 1 → Phase 4):

- enable/disable
- poll and scan intervals
- default suspect threshold
- capture stack traces (optional, default off)
- max tracked objects (backpressure)
- sampling rate
- include/exclude prefixes
- per-label / per-type thresholds
- reference strength (WEAK vs SOFT)
- optional JMX enable

**`core/LeakKey`**

Metadata describing what you’re tracking:

- `typeName`
- `label`
- optional string context map (not used heavily yet, but reserved for safe metadata)

### 3.2 Tracking (tracker)

**`tracker/TrackedRef`**

Sealed interface representing a tracked reference + metadata:

- id
- createdAtNanos
- suspectAfterMs
- key (type+label)
- optional captured stack trace
- helper methods: `ageMs(...)`, `isSuspect(...)`

**`tracker/WeakTrackedReference`** and **`tracker/SoftTrackedReference`**

Concrete implementations that extend JVM reference types:

- Weak: cleared when unreachable
- Soft: often cleared under memory pressure (collector-dependent)

**`tracker/TrackerRegistry`**

Holds active tracked refs in a concurrent map:

- id generation
- add/remove
- `summarize(now)` aggregates:
  - pending count
  - suspect count
  - oldest pending age
  - top labels (simple frequency-based)

### 3.3 Monitoring (monitor)

**`monitor/ReferenceQueueDrainer`**

Drains the `ReferenceQueue`:

- removes cleared refs from registry
- emits `CLEARED` events
- increments cleared counter
- tracks `totalCleared` as a simple long-adder

**`monitor/LeakMonitor`**

Background monitor running on a single-thread `ScheduledExecutorService`:

- poll task: frequently drain queue
- scan task: build summary + emit suspect events

### 3.4 Reporting (report)

**`report/LeakEvent`** + **`report/LeakClassification`**

Structured events for tracked lifecycle:

- TRACKED / CLEARED / SUSPECT / DROPPED
- includes age and metadata (type/label, timestamps, optional stack)

**`report/LeakSummary`**

Aggregated view grouped by type:

- pending now
- total suspects
- oldest pending age
- per-type rollups with top labels

**`report/LeakReporter`**

Sink interface used by the detector/monitor:

- `report(event)`
- optional `reportSummary(summary)`

**Sinks in `report/sinks/`**

- `LoggingSink` (java.util.logging)
- `CallbackSink` (user-provided consumer)
- `JsonSink` (minimal JSON lines)
- `CompositeReporter` (fan-out to multiple sinks)

### 3.5 Metrics + JMX (Phase 4)

**`metrics/MetricsRegistry`**

Stores counters/gauges:

- tracked/cleared/dropped/suspects totals
- pending by type (from summary)
- oldest pending age

**`metrics/jmx/JmxMetricsBridge`**

Optional MBean registration (if enabled in config):

- exposes a small set of counters to JMX clients

---

## 4) Weak vs Soft references (why both exist)

### Weak references

Best default for leak detection:

- if the object becomes unreachable, it should be cleared eventually
- staying pending likely indicates accidental strong retention

### Soft references

Behave differently:

- a SoftReference referent may remain alive until the JVM feels memory pressure
- this can be used as an educational example or for experimenting with cache-like retention

The project includes a memory pressure helper to encourage clearing in tests/examples.

---

## 5) Memory pressure simulator (Phase 4)

`examples/MemoryPressure` allocates temporary byte arrays and discards them.

This is **best-effort**:

- It’s useful in examples/tests to encourage GC.
- It should not be relied upon in production logic to “force” GC.

---

## 6) Examples and demo runner

### Demo runner

`src/main/java/org/leakdetector/Main.java` runs:

- non-leak scenario (object should clear eventually)
- static retention scenario (should become suspect)
- backpressure scenario (drops when registry is full)
- soft reference scenario (best-effort clear under pressure)

### Examples directory

- `example/StaticLeakExample.java` — static retention leak loop
- `example/WeakVsSoftExample.java` — compares pending behavior under pressure

---

## 7) How to run

Run tests:

```bash
env GRADLE_USER_HOME=/tmp/gradle-user-home ./gradlew test
```

Run the demo:

- From IDE: run `org.leakdetector.Main`
- Or add the Gradle `application` plugin if you want `./gradlew run` (not required for the library itself)

---

## 8) What “suspect” means (interpretation guidance)

A suspect is: “tracked object older than its threshold and still not cleared”.

Common causes:

- real leak (static caches, listeners not removed, thread-locals, unbounded maps)
- legitimate long-lived object (false positive)
- GC simply has not run yet (false positive)

Recommended practice:

- Treat suspect reports as **signals to investigate**, not as definitive proofs.
- Pair with profiling / heap dumps when you need the actual retaining chain.

