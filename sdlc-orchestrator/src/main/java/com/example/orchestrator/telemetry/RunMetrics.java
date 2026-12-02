package com.example.orchestrator.telemetry;

public record RunMetrics(long latencyMillis, int retries, long mttrMillis) {
}
