package com.yowyob.demo.adapter.in.web.dto;

import java.time.Instant;

public record UserDto(
        Long id,
        String email,
        String username,
        String firstName,
        String lastName,
        String phone,
        String city,
        String neighborhood,
        Integer age,
        String bio,
        String avatarUrl,
        Boolean isVerified,
        Instant createdAt
) {
}

