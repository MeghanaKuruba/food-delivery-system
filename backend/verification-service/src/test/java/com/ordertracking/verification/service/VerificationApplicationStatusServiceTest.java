package com.ordertracking.verification.service;

import com.ordertracking.verification.entity.VerificationApplication;
import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.ApplicantType;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.enums.VerificationStatus;
import com.ordertracking.verification.repository.VerificationApplicationRepository;
import com.ordertracking.verification.repository.VerificationDocumentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerificationApplicationStatusServiceTest {

    @Mock
    private VerificationApplicationRepository applicationRepository;

    @Mock
    private VerificationDocumentRepository documentRepository;

    @InjectMocks
    private VerificationApplicationStatusService statusService;

    @Test
    void marksApplicationVerifiedOnlyWhenEveryRequiredDocumentIsVerified() {
        List<VerificationDocument> documents = requiredDocuments(DocumentStatus.VERIFIED);
        assertEquals(VerificationStatus.VERIFIED, determine(documents));
    }

    @Test
    void leavesApplicationPendingWhenRequiredDocumentsAreMissing() {
        assertEquals(
                VerificationStatus.PENDING,
                determine(List.of(document(DocumentType.PAN, DocumentStatus.VERIFIED)))
        );
    }

    @Test
    void actionRequiredTakesPrecedenceWhenAnyDocumentNeedsReupload() {
        List<VerificationDocument> documents = requiredDocuments(DocumentStatus.MANUAL_REVIEW);
        documents.set(0, document(DocumentType.PAN, DocumentStatus.REUPLOAD_REQUIRED));

        assertEquals(VerificationStatus.ACTION_REQUIRED, determine(documents));
    }

    @Test
    void rejectedTakesPrecedenceOverOtherDocumentOutcomes() {
        List<VerificationDocument> documents = requiredDocuments(DocumentStatus.MANUAL_REVIEW);
        documents.set(0, document(DocumentType.PAN, DocumentStatus.REJECTED));
        documents.set(1, document(DocumentType.GST, DocumentStatus.REUPLOAD_REQUIRED));

        assertEquals(VerificationStatus.REJECTED, determine(documents));
    }

    private VerificationStatus determine(List<VerificationDocument> documents) {
        VerificationApplication application = VerificationApplication.builder()
                .id(100L)
                .applicantType(ApplicantType.RESTAURANT_OWNER)
                .status(VerificationStatus.PENDING)
                .build();
        when(applicationRepository.findById(100L)).thenReturn(Optional.of(application));
        when(documentRepository.findByVerificationApplicationId(100L)).thenReturn(documents);
        when(applicationRepository.save(application)).thenReturn(application);

        return statusService.refreshStatus(100L).getStatus();
    }

    private List<VerificationDocument> requiredDocuments(DocumentStatus status) {
        List<VerificationDocument> documents = new ArrayList<>();
        documents.add(document(DocumentType.PAN, status));
        documents.add(document(DocumentType.BUSINESS_REGISTRATION, status));
        documents.add(document(DocumentType.GST, status));
        documents.add(document(DocumentType.FSSAI, status));
        return documents;
    }

    private VerificationDocument document(DocumentType type, DocumentStatus status) {
        return VerificationDocument.builder()
                .documentId("DOC-" + type)
                .documentType(type)
                .status(status)
                .build();
    }
}
