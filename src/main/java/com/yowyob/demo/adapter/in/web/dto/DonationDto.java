package com.yowyob.demo.adapter.in.web.dto;

import com.yowyob.demo.domain.model.enums.DonationCondition;
import com.yowyob.demo.domain.model.enums.DonationStatus;
import java.time.Instant;
import java.util.List;

public record DonationDto(
        Long id,
        String title,
        String description,
        DonationCondition condition,
        DonationStatus status,
        String city,
        String neighborhood,
        Integer quantity,
        Long categoryId,
        String categoryName,
        String categorySlug,
        UserPublicDto donor,
        List<String> imageUrls,
        Integer waitingRequestsCount,
        Instant createdAt,
        Instant updatedAt
) {
}

