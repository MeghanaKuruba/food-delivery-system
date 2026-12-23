package com.ordertracking.verification.service.impl;

import com.ordertracking.verification.entity.VerificationApplication;
import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.ApplicantType;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.enums.VerificationStatus;
import com.ordertracking.verification.event.ApplicationSubmittedEvent;
import com.ordertracking.verification.mapper.VerificationMapper;
import com.ordertracking.verification.repository.VerificationApplicationRepository;
import com.ordertracking.verification.repository.VerificationDocumentRepository;
import com.ordertracking.verification.service.VerificationApplicationStatusService;
import com.ordertracking.verification.service.VerificationApplicationValidationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubmitApplicationTest {

    private static final Long APPLICATION_ID = 7L;

    @Mock
    private VerificationApplicationRepository applicationRepository;

    @Mock
    private VerificationMapper verificationMapper;

    @Spy
    private VerificationApplicationValidationService validationService;

    @Mock
    private VerificationDocumentRepository documentRepository;

    @Spy
    private DocumentStatusTransitionServiceImpl documentStatusTransitionService;

    @Mock
    private VerificationApplicationStatusService applicationStatusService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private VerificationServiceImpl verificationService;

    @Test
    void submitMovesUploadedDocumentsToUnderReviewAndStartsBackgroundVerification() {
        VerificationApplication application = application(
                VerificationStatus.PENDING,
                document("PAN-1", DocumentType.PAN, DocumentStatus.UPLOADED),
                document("GST-1", DocumentType.GST, DocumentStatus.UPLOADED),
                document("FSSAI-1", DocumentType.FSSAI, DocumentStatus.VERIFIED)
        );
        when(applicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));
        when(applicationStatusService.refreshStatus(APPLICATION_ID)).thenReturn(application);

        verificationService.submitApplication(APPLICATION_ID);

        assertEquals(DocumentStatus.UNDER_REVIEW, application.getDocuments().get(0).getStatus());
        assertEquals(DocumentStatus.UNDER_REVIEW, application.getDocuments().get(1).getStatus());
        assertEquals(DocumentStatus.VERIFIED, application.getDocuments().get(2).getStatus());

        ArgumentCaptor<ApplicationSubmittedEvent> event = ArgumentCaptor.forClass(ApplicationSubmittedEvent.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertEquals(APPLICATION_ID, event.getValue().applicationId());
        assertEquals(List.of("PAN-1", "GST-1"), event.getValue().documentIds());
    }

    @Test
    void submitFailsWhenRequiredDocumentIsMissing() {
        VerificationApplication application = application(
                VerificationStatus.PENDING,
                document("PAN-1", DocumentType.PAN, DocumentStatus.UPLOADED),
                document("GST-1", DocumentType.GST, DocumentStatus.UPLOADED)
        );
        when(applicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> verificationService.submitApplication(APPLICATION_ID)
        );

        assertTrue(exception.getMessage().contains("FSSAI"));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void submitFailsWhenADocumentStillNeedsReupload() {
        VerificationApplication application = application(
                VerificationStatus.ACTION_REQUIRED,
                document("PAN-1", DocumentType.PAN, DocumentStatus.REUPLOAD_REQUIRED),
                document("GST-1", DocumentType.GST, DocumentStatus.UPLOADED),
                document("FSSAI-1", DocumentType.FSSAI, DocumentStatus.VERIFIED)
        );
        when(applicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> verificationService.submitApplication(APPLICATION_ID)
        );

        assertTrue(exception.getMessage().contains("PAN"));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void submitFailsWhenThereIsNothingNewToVerify() {
        VerificationApplication application = application(
                VerificationStatus.UNDER_REVIEW,
                document("PAN-1", DocumentType.PAN, DocumentStatus.UNDER_REVIEW),
                document("GST-1", DocumentType.GST, DocumentStatus.UNDER_REVIEW),
                document("FSSAI-1", DocumentType.FSSAI, DocumentStatus.UNDER_REVIEW)
        );
        when(applicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));

        assertThrows(IllegalStateException.class, () -> verificationService.submitApplication(APPLICATION_ID));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void submitFailsForRejectedApplication() {
        VerificationApplication application = application(
                VerificationStatus.REJECTED,
                document("PAN-1", DocumentType.PAN, DocumentStatus.REJECTED),
                document("GST-1", DocumentType.GST, DocumentStatus.UPLOADED),
                document("FSSAI-1", DocumentType.FSSAI, DocumentStatus.UPLOADED)
        );
        when(applicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));

        assertThrows(IllegalStateException.class, () -> verificationService.submitApplication(APPLICATION_ID));
        verify(eventPublisher, never()).publishEvent(any());
    }

    private VerificationApplication application(VerificationStatus status, VerificationDocument... documents) {
        return VerificationApplication.builder()
                .id(APPLICATION_ID)
                .applicantType(ApplicantType.RESTAURANT_OWNER)
                .status(status)
                .documents(new ArrayList<>(List.of(documents)))
                .build();
    }

    private VerificationDocument document(String id, DocumentType type, DocumentStatus status) {
        return VerificationDocument.builder()
                .documentId(id)
                .documentType(type)
                .status(status)
                .build();
    }
}
