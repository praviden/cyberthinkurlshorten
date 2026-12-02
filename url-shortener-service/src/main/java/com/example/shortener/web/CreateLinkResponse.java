package com.example.shortener.web;

import java.time.OffsetDateTime;

public record CreateLinkResponse(
        String shortCode,
        String shortUrl,
        String originalUrl,
        OffsetDateTime createdAt,
        OffsetDateTime expiresAt) {
}
