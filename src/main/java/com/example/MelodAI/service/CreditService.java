package com.example.MelodAI.service;

import com.example.MelodAI.model.Music_Generated;
import com.example.MelodAI.repository.CreditsRepository;
import com.example.MelodAI.repository.ProcessedPaymentRepository;
import com.example.MelodAI.repository.mus_genRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CreditService {
    private final CreditsRepository credits;
    private final ProcessedPaymentRepository payments;

    @Transactional
    public boolean deductOne(Long userId) {
        return credits.tryDeductOne(userId) == 1;   // 0 rows updated = insufficient credits
    }

    @Transactional
    public void refundOne(Long userId) {
        credits.addCredits(userId, 1);
    }

    /** Returns true if credits were granted, false if this payment was already processed. */
    @Transactional
    public boolean grantForPayment(String sessionId, Long userId, int amount) {
        if (payments.insertIfAbsent(sessionId, userId, amount) == 1) {
            credits.addCredits(userId, amount);
            return true;
        }
        return false;
    }
}