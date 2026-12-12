package com.yowyob.demo.adapter.in.web.dto;

public record CategoryDto(
        Long id,
        String slug,
        String name,
        String description,
        String iconName
) {
}

