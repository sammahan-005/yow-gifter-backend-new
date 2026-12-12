package com.yowyob.demo.adapter.in.web.dto;

import java.time.Instant;

public record UserPublicDto(
        Long id,
        String username,
        String firstName,
        String city,
        String neighborhood,
        Integer age,
        String bio,
        String avatarUrl,
        Boolean isVerified,
        Instant createdAt
) {
}

