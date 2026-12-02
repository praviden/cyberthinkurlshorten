package com.example.shortener.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UrlSafetyValidatorTest {
    private final UrlSafetyValidator validator = new UrlSafetyValidator();

    @Test
    void acceptsHttpAndHttpsUrls() {
        assertEquals("https://example.com/path?q=1", validator.validate("https://example.com/path?q=1"));
        assertEquals("http://example.com", validator.validate("http://example.com"));
    }

    @Test
    void rejectsUnsupportedSchemesCredentialsAndLocalDestinations() {
        assertThrows(IllegalArgumentException.class, () -> validator.validate("file:///etc/passwd"));
        assertThrows(IllegalArgumentException.class, () -> validator.validate("https://user:pass@example.com"));
        assertThrows(IllegalArgumentException.class, () -> validator.validate("http://localhost:8080"));
        assertThrows(IllegalArgumentException.class, () -> validator.validate("http://192.168.1.10"));
        assertThrows(IllegalArgumentException.class, () -> validator.validate("http://[::1]/"));
        assertThrows(IllegalArgumentException.class, () -> validator.validate("http://[fc00::1]/"));
    }
}
