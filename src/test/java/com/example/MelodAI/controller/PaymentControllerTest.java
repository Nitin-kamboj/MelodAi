package com.example.MelodAI.controller;

import com.example.MelodAI.model.Users;
import com.example.MelodAI.repository.usersRepository;
import com.example.MelodAI.service.StripeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock
    private StripeService stripeService;

    @Mock
    private usersRepository usersRepository;

    @InjectMocks
    private PaymentController paymentController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(paymentController).build();
    }

    @Test
    void createCheckoutSession_returnsCheckoutUrlForStarterPackage() throws Exception {
        Users user = new Users();
        user.setId(1L);
        user.setUsername("nitin");
        user.setEmail("nitin@example.com");

        Authentication auth = new UsernamePasswordAuthenticationToken(
                "nitin", null, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        when(usersRepository.findByUsername("nitin")).thenReturn(Optional.of(user));
        when(stripeService.createCheckoutSession(eq(1L), any(), eq("nitin@example.com")))
                .thenReturn("https://checkout.stripe.com/c/pay/cs_test");

        mockMvc.perform(post("/api/payment/create-checkout-session")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"packageId":"STARTER"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checkoutUrl").value("https://checkout.stripe.com/c/pay/cs_test"));
    }

    @Test
    void createCheckoutSession_rejectsUnknownPackage() throws Exception {
        Authentication auth = new UsernamePasswordAuthenticationToken(
                "nitin", null, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        mockMvc.perform(post("/api/payment/create-checkout-session")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"packageId":"INVALID"}
                                """))
                .andExpect(status().isBadRequest());
    }
}