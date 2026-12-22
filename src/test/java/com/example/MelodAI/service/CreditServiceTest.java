package com.example.MelodAI.service;

import com.example.MelodAI.repository.CreditsRepository;
import com.example.MelodAI.repository.ProcessedPaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CreditServiceTest {

    @Mock
    private CreditsRepository creditsRepository;

    @Mock
    private ProcessedPaymentRepository processedPaymentRepository;

    @InjectMocks
    private CreditService creditService;

    @Test
    void grantForPayment_grantsCreditsOnceWhenNew(){
        when(processedPaymentRepository.insertIfAbsent("cs_test_1", 10L, 10)).thenReturn(1);
        when(creditsRepository.addCredits(10L,10)).thenReturn(1);

        boolean granted = creditService.grantForPayment("cs_test_1", 10L, 10);
        assertTrue(granted);
        verify(creditsRepository).addCredits(10L, 10);
    }

    @Test
    void grantForPayment_skipsDuplicateSession() {
        when(processedPaymentRepository.insertIfAbsent("cs_test_1", 10L, 10)).thenReturn(0);

        boolean granted = creditService.grantForPayment("cs_test_1", 10L, 10);

        assertFalse(granted);
        verify(creditsRepository, never()).addCredits(anyLong(), anyInt());
    }

    @Test
    void deductOne_returnsFalseWhenBalanceInsufficient() {
        when(creditsRepository.tryDeductOne(10L)).thenReturn(0);

        assertFalse(creditService.deductOne(10L));
    }


}
