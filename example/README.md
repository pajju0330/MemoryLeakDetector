# Examples

This directory contains runnable/portable examples for the memory leak detector library.

Recommended entrypoint:
- `src/main/java/org/leakdetector/Main.java` (manual test runner + demo)

Example scenarios included:
- normal object collection (non-leak)
- static retention (leak)
- soft reference clearing under memory pressure (best-effort)
