package com.yowyob.demo.adapter.in.web.dto;

import java.time.Instant;

public record NotificationDto(
        Long id,
        String type,
        String title,
        String body,
        String link,
        Boolean isRead,
        Instant createdAt
) {
}

