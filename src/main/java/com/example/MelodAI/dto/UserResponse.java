package com.example.MelodAI.dto;

import com.example.MelodAI.model.Users;

public record UserResponse(
        Long id,
        String username,
        String name,
        String email,
        Users.Role role
) {
    public static UserResponse from(Users u) {
        return new UserResponse(
                u.getId(),
                u.getUsername(),
                u.getName(),
                u.getEmail(),
                u.getRole()
        );
    }
}
