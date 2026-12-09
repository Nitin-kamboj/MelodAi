package com.example.MelodAI.service;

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

    public String createCheckoutSession(Long amount, String productName, String email) throws StripeException {
        // Redirect URLs after payment success or cancellation
        String successUrl = frontendUrl + "/dashboard?session_id={CHECKOUT_SESSION_ID}";
        String cancelUrl = frontendUrl + "/checkout";

        SessionCreateParams.Builder paramsBuilder = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(successUrl)
                .setCancelUrl(cancelUrl)
                .addLineItem(
                        SessionCreateParams.LineItem.builder()
                                .setQuantity(1L)
                                .setPriceData(
                                        SessionCreateParams.LineItem.PriceData.builder()
                                                .setCurrency("usd")
                                                .setUnitAmount(amount) // Amount in cents (e.g., $10.00 = 1000)
                                                .setProductData(
                                                        SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                                                .setName(productName)
                                                                .build()
                                                )
                                                .build()
                                )
                                .build()
                );

        if (email != null && !email.isBlank()) {
            paramsBuilder.setCustomerEmail(email);
        }




        // Create a Stripe Checkout Session
        Session session = Session.create(paramsBuilder.build());

        // Return the secure Stripe-hosted payment URL
        return session.getUrl();
    }
}