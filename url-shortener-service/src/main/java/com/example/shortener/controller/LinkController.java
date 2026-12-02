package com.example.shortener.controller;

import com.example.shortener.service.LinkService;
import com.example.shortener.web.AnalyticsResponse;
import com.example.shortener.web.CreateLinkRequest;
import com.example.shortener.web.CreateLinkResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/links")
public class LinkController {
    private final LinkService linkService;

    public LinkController(LinkService linkService) {
        this.linkService = linkService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateLinkResponse create(@Valid @RequestBody CreateLinkRequest request,
                                     @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey) {
        return linkService.create(request, idempotencyKey);
    }

    @GetMapping("/{shortCode}/analytics")
    public AnalyticsResponse analytics(@PathVariable String shortCode) {
        return new AnalyticsResponse(shortCode, linkService.clickCount(shortCode));
    }
}
