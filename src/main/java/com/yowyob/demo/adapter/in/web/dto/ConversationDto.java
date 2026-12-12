package com.yowyob.demo.adapter.in.web.dto;

import java.time.Instant;

public record ConversationDto(
        Long id,
        Long donationId,
        String donationTitle,
        String donationImageUrl,
        String donationStatus,
        Long donorId,
        String donorName,
        Long beneficiaryId,
        String beneficiaryName,
        UserPublicDto contact,
        String lastMessage,
        Instant lastMessageAt,
        Instant createdAt
) {
}

