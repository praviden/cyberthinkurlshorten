package com.example.shortener.config;

public record RateLimitWindow(long startedAtMillis, int requests) {
}
