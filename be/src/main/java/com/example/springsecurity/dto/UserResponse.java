package com.example.springsecurity.dto;

import com.example.springsecurity.domain.entity.User;

public record UserResponse(
    Long id,
    String email,
    String name,
    String profileImageUrl,
    String provider,
    String role
) {
    public static UserResponse from(User user) {
        return new UserResponse(
            user.getId(),
            user.getEmail(),
            user.getName(),
            user.getProfileImageUrl(),
            user.getProvider().name(),
            user.getRole().name()
        );
    }
}
