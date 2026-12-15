package com.example.MelodAI.service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.MelodAI.model.Credits;
import com.example.MelodAI.model.RefreshToken;
import com.example.MelodAI.model.Users;
import com.example.MelodAI.repository.RefreshTokenRepository;
import com.example.MelodAI.repository.CreditsRepository;
import com.example.MelodAI.repository.usersRepository;
import com.example.MelodAI.security.jwtUtil;

import jakarta.transaction.Transactional;
import com.example.MelodAI.dto.RegisterRequest;
import com.example.MelodAI.dto.UserResponse;

@Service
public class Userservice {

    @Autowired
    private usersRepository usersRepository;

    @Autowired
    private CreditsRepository creditsRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private jwtUtil jwtUtil;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Value("${refreshTokenExpirationMs}")
    private long refreshTokenExpirationMs;

    @Transactional
    public UserResponse registerUser(RegisterRequest request) {
        String username = request.username().trim();
        String email = request.email().trim();

        if (usersRepository.findByUsername(username).isPresent()) {
            throw new RuntimeException("Username is already taken!");
        }

        if (usersRepository.findByEmail(email).isPresent()) {
            throw new RuntimeException("Email is already registered!");
        }

        Users user = new Users();
        user.setUsername(username);
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(Users.Role.USER);

        Users savedUser = usersRepository.save(user);

        Credits initialCredits = new Credits();
        initialCredits.setUser(savedUser);
        initialCredits.setCredits(10);

        creditsRepository.save(initialCredits);

        return UserResponse.from(savedUser);
    }

    @Transactional
    public Map<String, String> loginUser(String username, String password){
        Users user = usersRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found!"));

        if(passwordEncoder.matches(password, user.getPassword())){
            String accessToken = jwtUtil.generateAccessToken(username);
            RefreshToken refreshToken = generateRefreshToken(user);

            Map<String, String> response = new HashMap<>();
            response.put("accessToken", accessToken);
            response.put("refreshToken", refreshToken.getToken());
            response.put("username", username);

            return response;
        } else {
            throw new RuntimeException("Invalid username or password!");
        }
    }

    // this function is used in login only
    @Transactional
    public RefreshToken generateRefreshToken(Users user){
        refreshTokenRepository.deleteByUser(user);
        refreshTokenRepository.flush();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setToken(jwtUtil.generateRefreshToken(user.getUsername()));
        refreshToken.setExpirationDate(Instant.now().plusMillis(refreshTokenExpirationMs));

        return refreshTokenRepository.save(refreshToken);
    }

    @Transactional
    public Map<String, String> refreshAccessToken(String requestRefreshToken) {
        RefreshToken token = refreshTokenRepository.findByToken(requestRefreshToken)
                .orElseThrow(() -> new RuntimeException("Refresh token not found!"));

        boolean validForOwner = jwtUtil.usernameFromRefreshToken(requestRefreshToken)
                .filter(name -> name.equals(token.getUser().getUsername()))
                .isPresent();

        if (token.getExpirationDate().isBefore(Instant.now()) || !validForOwner) {
            refreshTokenRepository.delete(token);
            throw new RuntimeException("Refresh token has expired. Please log in again.");
        }

        String newAccessToken = jwtUtil.generateAccessToken(token.getUser().getUsername());

        Map<String, String> response = new HashMap<>();
        response.put("accessToken", newAccessToken);
        response.put("refreshToken", requestRefreshToken);
        return response;
    }

    @Transactional
    public void logoutUser(Authentication authentication) {

        // Check whether the user is authenticated
        if (authentication == null ||
                !authentication.isAuthenticated()) {
            throw new RuntimeException("Unauthorized");
        }

        // Extract username from authentication
        String username = authentication.getName();

        // Find user in database
        Users user = usersRepository.findByUsername(username)
                .orElseThrow(() ->
                        new RuntimeException("User not found!")
                );

        // Delete user's refresh token
        refreshTokenRepository.deleteByUser(user);
    }
}