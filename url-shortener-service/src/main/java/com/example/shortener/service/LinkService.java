package com.example.shortener.service;

import com.example.shortener.model.ClickEvent;
import com.example.shortener.model.IdempotencyRecord;
import com.example.shortener.model.ShortLink;
import com.example.shortener.repository.ClickEventRepository;
import com.example.shortener.repository.IdempotencyRecordRepository;
import com.example.shortener.repository.ShortLinkRepository;
import com.example.shortener.web.CreateLinkRequest;
import com.example.shortener.web.CreateLinkResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.github.benmanes.caffeine.cache.Cache;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class LinkService {
    private static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final int SHORT_CODE_LENGTH = 7;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ShortLinkRepository shortLinkRepository;
    private final ClickEventRepository clickEventRepository;
    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final UrlSafetyValidator urlSafetyValidator;
    private final AnalyticsService analyticsService;
    private final Cache<String, CachedLink> redirectCache;
    private final String baseUrl;

    public LinkService(ShortLinkRepository shortLinkRepository,
                       ClickEventRepository clickEventRepository,
                       IdempotencyRecordRepository idempotencyRecordRepository,
                       UrlSafetyValidator urlSafetyValidator,
                       AnalyticsService analyticsService,
                       Cache<String, CachedLink> redirectCache,
                       @Value("${shortener.base-url}") String baseUrl) {
        this.shortLinkRepository = shortLinkRepository;
        this.clickEventRepository = clickEventRepository;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.urlSafetyValidator = urlSafetyValidator;
        this.analyticsService = analyticsService;
        this.redirectCache = redirectCache;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    @Transactional
    public CreateLinkResponse create(CreateLinkRequest request, String idempotencyKey) {
        String originalUrl = urlSafetyValidator.validate(request.url());
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        if (request.expiresAt() != null && !request.expiresAt().isAfter(now)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "expiresAt must be in the future");
        }

        String requestHash = sha256(originalUrl + "\n" + request.customCode() + "\n" + request.expiresAt());
        if (idempotencyKey != null) {
            if (idempotencyKey.isBlank() || idempotencyKey.length() > 128) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Idempotency-Key must contain 1 to 128 characters");
            }
            Optional<IdempotencyRecord> existing = idempotencyRecordRepository.findById(idempotencyKey);
            if (existing.isPresent()) {
                IdempotencyRecord record = existing.get();
                if (!record.getRequestHash().equals(requestHash)) {
                    throw new ApiException(HttpStatus.CONFLICT, "Idempotency-Key was already used for a different request");
                }
                return toResponse(shortLinkRepository.findById(record.getShortCode())
                        .orElseThrow(() -> new ApiException(HttpStatus.GONE, "Idempotent link is no longer available")));
            }
        }

        String shortCode = request.customCode();
        if (shortCode != null) {
            if (shortLinkRepository.existsById(shortCode)) {
                throw new ApiException(HttpStatus.CONFLICT, "Short code is already in use");
            }
        } else {
            shortCode = generateUniqueCode();
        }

        ShortLink link = shortLinkRepository.save(new ShortLink(shortCode, originalUrl, now, request.expiresAt()));
        if (idempotencyKey != null) {
            idempotencyRecordRepository.save(new IdempotencyRecord(idempotencyKey, requestHash, shortCode, now));
        }
        redirectCache.put(shortCode, new CachedLink(originalUrl, request.expiresAt()));
        return toResponse(link);
    }

    @Transactional
    public String resolveAndRecordClick(String shortCode, String referrer, String userAgent) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        CachedLink cached = redirectCache.getIfPresent(shortCode);
        String target;
        if (cached != null) {
            if (cached.expiresAt() != null && !cached.expiresAt().isAfter(now)) {
                redirectCache.invalidate(shortCode);
                throw new ApiException(HttpStatus.NOT_FOUND, "Short link was not found");
            }
            target = cached.originalUrl();
        } else {
            ShortLink link = shortLinkRepository.findById(shortCode)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Short link was not found"));
            if (link.getExpiresAt() != null && !link.getExpiresAt().isAfter(now)) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Short link was not found");
            }
            target = link.getOriginalUrl();
            redirectCache.put(shortCode, new CachedLink(target, link.getExpiresAt()));
        }

        clickEventRepository.save(new ClickEvent(shortCode, now, truncate(referrer, 2048), truncate(userAgent, 512)));
        return target;
    }

    @Transactional(readOnly = true)
    public long clickCount(String shortCode) {
        if (!shortLinkRepository.existsById(shortCode)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Short link was not found");
        }
        return analyticsService.clickCount(shortCode);
    }

    private String generateUniqueCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder code = new StringBuilder(SHORT_CODE_LENGTH);
            for (int i = 0; i < SHORT_CODE_LENGTH; i++) {
                code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
            }
            if (!shortLinkRepository.existsById(code.toString())) {
                return code.toString();
            }
        }
        throw new IllegalStateException("Could not allocate a unique short code");
    }

    private CreateLinkResponse toResponse(ShortLink link) {
        return new CreateLinkResponse(link.getShortCode(), baseUrl + "/" + link.getShortCode(),
                link.getOriginalUrl(), link.getCreatedAt(), link.getExpiresAt());
    }

    private String truncate(String value, int maxLength) {
        return value == null || value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
