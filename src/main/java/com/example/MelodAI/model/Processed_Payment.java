package com.example.MelodAI.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

@Entity
@Table(name = "processed_payments")
@Data
public class Processed_Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "stripe_session_id", nullable = false, unique = true)
    private String stripeSessionId;
    private Long userId;
    private Integer creditsGranted;
    private Instant processedAt = Instant.now();
}
