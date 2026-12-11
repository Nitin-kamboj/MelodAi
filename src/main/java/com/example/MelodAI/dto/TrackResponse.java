package com.example.MelodAI.dto;

import com.example.MelodAI.model.Music_Generated;

public record TrackResponse(
        Long id,
        Long userId,
        String username,
        String title,
        String status,
        String filePath
) {
    public static TrackResponse from(Music_Generated t) {
        return new TrackResponse(
                t.getId(),
                t.getUser() != null ? t.getUser().getId() : null,
                t.getUser() != null ? t.getUser().getUsername() : null,
                t.getTitle(),
                t.getStatus(),
                t.getFilePath()
        );
    }
}