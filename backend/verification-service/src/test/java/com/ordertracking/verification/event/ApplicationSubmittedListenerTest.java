package com.ordertracking.verification.event;

import com.ordertracking.verification.service.VerificationDocumentVerificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationSubmittedListenerTest {

    @Mock
    private VerificationDocumentVerificationService verificationDocumentVerificationService;

    @InjectMocks
    private ApplicationSubmittedListener listener;

    @Test
    void verifiesEveryDocumentEvenWhenOneFails() {
        when(verificationDocumentVerificationService.verifyDocument("PAN-1"))
                .thenThrow(new RuntimeException("OCR crashed"));

        listener.onApplicationSubmitted(new ApplicationSubmittedEvent(1L, List.of("PAN-1", "GST-1")));

        verify(verificationDocumentVerificationService).verifyDocument("PAN-1");
        verify(verificationDocumentVerificationService).verifyDocument("GST-1");
    }
}
