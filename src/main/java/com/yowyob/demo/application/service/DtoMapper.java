package com.yowyob.demo.application.service;

import com.yowyob.demo.adapter.in.web.dto.CategoryDto;
import com.yowyob.demo.adapter.in.web.dto.UserDto;
import com.yowyob.demo.adapter.in.web.dto.UserPublicDto;
import com.yowyob.demo.adapter.out.persistence.entity.CategoryEntity;
import com.yowyob.demo.adapter.out.persistence.entity.UserEntity;

final class DtoMapper {

    private DtoMapper() {
    }

    static UserDto toUserDto(UserEntity user) {
        return new UserDto(
                user.getId(),
                user.getEmail(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhone(),
                user.getCity(),
                user.getNeighborhood(),
                user.getAge(),
                user.getBio(),
                user.getAvatarUrl(),
                user.isVerified(),
                user.getCreatedAt()
        );
    }

    static UserPublicDto toUserPublicDto(UserEntity user) {
        return new UserPublicDto(
                user.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getCity(),
                user.getNeighborhood(),
                user.getAge(),
                user.getBio(),
                user.getAvatarUrl(),
                user.isVerified(),
                user.getCreatedAt()
        );
    }

    static CategoryDto toCategoryDto(CategoryEntity category) {
        return new CategoryDto(
                category.getId(),
                category.getSlug(),
                category.getName(),
                category.getDescription(),
                category.getIconName()
        );
    }

    static String displayName(UserEntity user) {
        return user.getFirstName() != null ? user.getFirstName() : user.getUsername();
    }
}

