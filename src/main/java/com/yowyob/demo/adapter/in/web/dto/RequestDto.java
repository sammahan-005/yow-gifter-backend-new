package com.yowyob.demo.adapter.in.web.dto;

import com.yowyob.demo.domain.model.enums.RequestStatus;
import java.time.Instant;

public record RequestDto(
        Long id,
        Long donationId,
        String donationTitle,
        Long beneficiaryId,
        UserPublicDto beneficiary,
        RequestStatus status,
        Integer positionInQueue,
        Instant requestedAt,
        Instant expiresAt,
        Instant createdAt
) {
}

