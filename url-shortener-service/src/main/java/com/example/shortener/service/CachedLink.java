package com.example.shortener.service;

import java.time.OffsetDateTime;

public record CachedLink(String originalUrl, OffsetDateTime expiresAt) {
}
