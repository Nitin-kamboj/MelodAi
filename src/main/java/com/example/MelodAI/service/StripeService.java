package com.example.MelodAI.service;

import com.example.MelodAI.dto.CreditPackage;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class StripeService {

    @Value("${stripe-secret-key}")
    private String secretKey;

    @Value("${server.frontend.url:http://localhost:3000}")
    private String frontendUrl;

    @PostConstruct
    public void init() {
        Stripe.apiKey = secretKey;
    }

    public String createCheckoutSession(Long userId, CreditPackage pkg, String email)
            throws StripeException {

        SessionCreateParams.Builder paramsBuilder = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(frontendUrl + "/dashboard?session_id={CHECKOUT_SESSION_ID}")
                .setCancelUrl(frontendUrl + "/checkout")
                .setClientReferenceId(String.valueOf(userId))            // who is paying
                .putMetadata("credits", String.valueOf(pkg.credits()))   // what they bought
                .addLineItem(
                        SessionCreateParams.LineItem.builder()
                                .setQuantity(1L)
                                .setPriceData(
                                        SessionCreateParams.LineItem.PriceData.builder()
                                                .setCurrency("usd")
                                                .setUnitAmount(pkg.priceCents())   // server-defined price
                                                .setProductData(
                                                        SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                                                .setName(pkg.credits() + " MelodAI Credits")
                                                                .build()
                                                )
                                                .build()
                                )
                                .build()
                );

        if (email != null && !email.isBlank()) {
            paramsBuilder.setCustomerEmail(email);   // convenience only, not used for matching
        }

        return Session.create(paramsBuilder.build()).getUrl();
    }
}