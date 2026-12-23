package com.ordertracking.verification.service.impl;

import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.repository.VerificationDocumentRepository;
import com.ordertracking.verification.service.VerificationEngine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerifyDocumentGuardTest {

    @Mock
    private VerificationDocumentRepository documentRepository;

    @Mock
    private VerificationEngine verificationEngine;

    @InjectMocks
    private VerificationDocumentVerificationServiceImpl service;

    @Test
    void uploadedDocumentIsNotVerifiedBeforeApplicationIsSubmitted() {
        VerificationDocument document = VerificationDocument.builder()
                .documentId("PAN-12345678")
                .documentType(DocumentType.PAN)
                .status(DocumentStatus.UPLOADED)
                .build();
        when(documentRepository.findById("PAN-12345678")).thenReturn(Optional.of(document));

        assertThrows(IllegalStateException.class, () -> service.verifyDocument("PAN-12345678"));

        verify(verificationEngine, never()).verify(any());
    }
}
