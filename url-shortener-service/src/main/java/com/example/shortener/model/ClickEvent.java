package com.example.shortener.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "click_events")
public class ClickEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String shortCode;

    @Column(nullable = false)
    private OffsetDateTime clickedAt;

    @Column(length = 2048)
    private String referrer;

    @Column(length = 512)
    private String userAgent;

    protected ClickEvent() {
    }

    public ClickEvent(String shortCode, OffsetDateTime clickedAt, String referrer, String userAgent) {
        this.shortCode = shortCode;
        this.clickedAt = clickedAt;
        this.referrer = referrer;
        this.userAgent = userAgent;
    }
}
