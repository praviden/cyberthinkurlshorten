package com.example.shortener.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record CreateLinkRequest(
        @NotBlank @Size(max = 2048) String url,
        @Pattern(regexp = "[A-Za-z0-9_-]{3,32}") String customCode,
        OffsetDateTime expiresAt) {
}
