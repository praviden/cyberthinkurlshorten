package com.example.shortener.service;

import com.example.shortener.repository.ClickEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {
    private final ClickEventRepository clickEventRepository;

    public AnalyticsService(ClickEventRepository clickEventRepository) {
        this.clickEventRepository = clickEventRepository;
    }

    @Transactional(readOnly = true)
    public long clickCount(String shortCode) {
        return clickEventRepository.countByShortCode(shortCode);
    }
}
