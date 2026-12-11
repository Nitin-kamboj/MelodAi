package com.example.MelodAI.controller;

import com.example.MelodAI.dto.TrackResponse;
import com.example.MelodAI.model.Music_Generated;
import com.example.MelodAI.model.Users;
import com.example.MelodAI.repository.usersRepository;
import com.example.MelodAI.service.MusicService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/music")
public class MusicController {

    @Autowired
    private MusicService musicService;

    @Autowired
    private usersRepository usersRepository;

    // Generate music from Lyria (Google AI)
    @PostMapping("/generate_music")
    public ResponseEntity<?> generateMusic(@RequestParam String prompt, Authentication authentication) {
        try {
            String username = authentication.getName();
            Users user = usersRepository.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("Authenticated user not found."));

            Music_Generated track = musicService.musicGenerated(user.getId(), prompt);
            return new ResponseEntity<>(TrackResponse.from(track), HttpStatus.ACCEPTED);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.BAD_REQUEST);
        }
    }

    // 1. Check the status of a specific track id (owner only)
    @GetMapping("/status/{trackId}")
    public ResponseEntity<?> getTrackStatus(@PathVariable Long trackId, Authentication authentication) {
        try {
            Music_Generated track = musicService.getTrackStatus(trackId);

            if (track.getUser() == null || !track.getUser().getUsername().equals(authentication.getName())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You do not have access to this track.");
            }

            return ResponseEntity.ok(TrackResponse.from(track));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    // 2. Fetch the entire song history for a user by ID (owner only)
    @GetMapping("/{userId}")
    public ResponseEntity<?> getUserLibrary(@PathVariable Long userId, Authentication authentication) {
        Users currentUser = usersRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Authenticated user not found."));

        if (userId == null || currentUser.getId() != userId) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You cannot view another user's library.");
        }

        List<TrackResponse> tracks = musicService.getUserMusicLibrary(userId)
                .stream()
                .map(TrackResponse::from)
                .toList();

        return ResponseEntity.ok(tracks);
    }

    // 3. Fetch the logged-in user's music library securely via JWT token
    @GetMapping("/my-library")
    public ResponseEntity<?> getMyMusicLibrary(Authentication authentication) {
        try {
            String username = authentication.getName();

            Users user = usersRepository.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("Authenticated user not found."));

            List<TrackResponse> userTracks = musicService.getUserMusicLibrary(user.getId())
                    .stream()
                    .map(TrackResponse::from)
                    .toList();

            return ResponseEntity.ok(userTracks);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
        }
    }

    // Get all music generated (Global feed - safe DTO without user password hashes)
    @GetMapping("/all")
    public ResponseEntity<List<TrackResponse>> getAllMusic() {
        List<TrackResponse> allTracks = musicService.getAllMusicService()
                .stream()
                .map(TrackResponse::from)
                .toList();

        return ResponseEntity.ok(allTracks);
    }
}