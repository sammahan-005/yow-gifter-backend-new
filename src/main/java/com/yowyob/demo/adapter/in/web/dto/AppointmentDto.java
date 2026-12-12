package com.yowyob.demo.adapter.in.web.dto;

import java.time.Instant;

public record AppointmentDto(
        Long id,
        Long conversationId,
        Long donationId,
        String donationTitle,
        String donationImageUrl,
        String donationStatus,
        Instant scheduledAt,
        String location,
        String status,
        String role,
        UserPublicDto counterpart,
        Instant completedAt
) {
}

