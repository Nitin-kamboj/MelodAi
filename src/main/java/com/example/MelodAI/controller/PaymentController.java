package com.example.MelodAI.controller;

import com.example.MelodAI.dto.CreditPackage;
import com.example.MelodAI.model.Users;
import com.example.MelodAI.repository.usersRepository;
import com.example.MelodAI.service.StripeService;
import com.stripe.exception.StripeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    @Autowired
    private StripeService stripeService;

    @Autowired
    private usersRepository usersRepository;

    @PostMapping("/create-checkout-session")
    public ResponseEntity<?> createCheckoutSession(@RequestBody Map<String, String> request,
                                                   Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        // The client only says WHICH package; the server decides price and credits
        CreditPackage pkg = CreditPackage.ALL.get(request.get("packageId"));
        if (pkg == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Unknown package"));
        }

        Users user = usersRepository.findByUsername(authentication.getName())
                .orElse(null);
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        try {
            String checkoutUrl = stripeService.createCheckoutSession(user.getId(), pkg, user.getEmail());
            return ResponseEntity.ok(Map.of("checkoutUrl", checkoutUrl));
        } catch (StripeException ex) {
            log.error("Stripe checkout creation failed for user {}", user.getId(), ex);
            return ResponseEntity.status(502).body(Map.of("error", "Could not start checkout"));
        }
    }
}