package com.example.MelodAI.controller;

import com.example.MelodAI.service.CreditService;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
public class WebhookController {

    private final CreditService creditService;

    @Value("${stripe.webhook.secret}")
    private String endpointSecret;

    @PostMapping("/webhook")
    public ResponseEntity<String> handleStripeWebhook(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String sigHeader) {

        // 1. Verify the request really came from Stripe
        Event event;
        try {
            event = Webhook.constructEvent(payload, sigHeader, endpointSecret);
        } catch (SignatureVerificationException e) {
            log.warn("Invalid Stripe signature");
            return ResponseEntity.badRequest().body("Invalid signature");
        } catch (Exception e) {
            log.warn("Webhook parsing error", e);
            return ResponseEntity.badRequest().body("Parsing error");
        }

        // 2. Only handle the event we care about; acknowledge the rest
        if (!"checkout.session.completed".equals(event.getType())) {
            return ResponseEntity.ok("Ignored");
        }

        // 3. Deserialize (with your fallback for API-version mismatches)
        EventDataObjectDeserializer deserializer = event.getDataObjectDeserializer();
        StripeObject stripeObject = deserializer.getObject().orElseGet(() -> {
            try {
                return deserializer.deserializeUnsafe();
            } catch (Exception e) {
                log.error("Unsafe deserialization failed for event {}", event.getId(), e);
                return null;
            }
        });

        if (!(stripeObject instanceof Session session)) {
            log.error("Could not read checkout session from event {}", event.getId());
            return ResponseEntity.status(500).body("Deserialization failed"); // 500 = Stripe retries
        }

        // 4. Don't grant credits until the money has actually arrived
        if (!"paid".equals(session.getPaymentStatus())) {
            log.info("Session {} not paid yet (status={})", session.getId(), session.getPaymentStatus());
            return ResponseEntity.ok("Not paid yet");
        }

        // 5. Grant credits idempotently, using what WE put on the session at checkout
        try {
            Long userId = Long.valueOf(session.getClientReferenceId());
            int credits = Integer.parseInt(session.getMetadata().get("credits"));

            boolean granted = creditService.grantForPayment(session.getId(), userId, credits);
            log.info("Session {} user {} credits {} granted={}", session.getId(), userId, credits, granted);
        } catch (Exception e) {
            log.error("Webhook processing failed for session {}", session.getId(), e);
            return ResponseEntity.status(500).body("Processing failed");   // Stripe will retry; safe because idempotent
        }

        return ResponseEntity.ok("OK");
    }
}