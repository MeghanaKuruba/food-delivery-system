package com.ordertracking.verification.service.impl;

import com.ordertracking.verification.dto.VerificationDocumentResponse;
import com.ordertracking.verification.entity.VerificationApplication;
import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.ApplicantType;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.mapper.VerificationMapper;
import com.ordertracking.verification.repository.PanVerificationRecordRepository;
import com.ordertracking.verification.repository.VerificationApplicationRepository;
import com.ordertracking.verification.repository.VerificationDocumentRepository;
import com.ordertracking.verification.service.DocumentStatusTransitionService;
import com.ordertracking.verification.service.VerificationApplicationStatusService;
import com.ordertracking.verification.service.VerificationEngine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ManualPanReviewDecisionTest {

    @Mock
    private VerificationDocumentRepository documentRepository;

    @Mock
    private PanVerificationRecordRepository panVerificationRecordRepository;

    @Mock
    private VerificationApplicationRepository applicationRepository;

    @Mock
    private DocumentStatusTransitionService statusTransitionService;

    @Mock
    private VerificationApplicationStatusService applicationStatusService;

    @Mock
    private VerificationEngine verificationEngine;

    @Mock
    private VerificationMapper mapper;

    @InjectMocks
    private VerificationDocumentVerificationServiceImpl service;

    @Test
    void reviewerCanRejectManualReviewDocumentWithReason() {
        VerificationApplication application = VerificationApplication.builder()
                .id(9L)
                .applicantType(ApplicantType.RESTAURANT_OWNER)
                .build();
        VerificationDocument document = VerificationDocument.builder()
                .documentId("PAN-12345678")
                .documentType(DocumentType.PAN)
                .verificationApplication(application)
                .status(DocumentStatus.MANUAL_REVIEW)
                .build();
        VerificationDocumentResponse response = VerificationDocumentResponse.builder()
                .documentId(document.getDocumentId())
                .status(DocumentStatus.REJECTED)
                .rejectionReason("Name mismatch confirmed by reviewer")
                .build();

        when(documentRepository.findById(document.getDocumentId())).thenReturn(Optional.of(document));
        when(documentRepository.save(document)).thenReturn(document);
        when(panVerificationRecordRepository.findById(document.getDocumentId())).thenReturn(Optional.empty());
        when(mapper.toVerificationDocumentResponse(document)).thenReturn(response);
                doAnswer(invocation -> {
                        document.setStatus(invocation.getArgument(1));
                        return null;
                }).when(statusTransitionService).transition(document, DocumentStatus.REJECTED);

        VerificationDocumentResponse result = service.resolveManualReview(
                document.getDocumentId(),
                DocumentStatus.REJECTED,
                "Name mismatch confirmed by reviewer"
        );

        assertEquals(DocumentStatus.REJECTED, result.getStatus());
        assertEquals(DocumentStatus.REJECTED, document.getStatus());
        verify(statusTransitionService).transition(document, DocumentStatus.REJECTED);
        verify(applicationStatusService).refreshStatus(9L);
    }

    @Test
    void reviewerCannotRejectWithoutReason() {
        VerificationDocument document = VerificationDocument.builder()
                .documentId("PAN-12345678")
                .status(DocumentStatus.MANUAL_REVIEW)
                .build();
        when(documentRepository.findById(document.getDocumentId())).thenReturn(Optional.of(document));

        assertThrows(IllegalArgumentException.class, () -> service.resolveManualReview(
                document.getDocumentId(),
                DocumentStatus.REJECTED,
                " "
        ));
    }
}
