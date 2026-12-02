package com.example.orchestrator.telemetry;

public class MetricsCalculator {
    public RunMetrics calculate(long elapsedNanos, int retries, long recoveryMillis) {
        long latencyMillis = Math.max(0, elapsedNanos / 1_000_000);
        long mttrMillis = retries == 0 ? 0 : Math.max(0, recoveryMillis / retries);
        return new RunMetrics(latencyMillis, retries, mttrMillis);
    }
}
