package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.PanVerificationRecord;
import com.ordertracking.verification.entity.GstVerificationRecord;
import com.ordertracking.verification.entity.VerificationApplication;
import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.ApplicantType;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DataJpaTest
class PanVerificationRecordRepositoryTest {

    @Autowired
    private VerificationApplicationRepository applicationRepository;

    @Autowired
    private VerificationDocumentRepository documentRepository;

    @Autowired
    private PanVerificationRecordRepository panVerificationRecordRepository;

        @Autowired
        private GstVerificationRecordRepository gstVerificationRecordRepository;

    @Test
    void createsRecordWithDocumentIdDerivedByMapsId() {
        VerificationApplication application = applicationRepository.save(
                VerificationApplication.builder()
                        .authUserId(123L)
                        .applicantType(ApplicantType.RESTAURANT_OWNER)
                        .referenceId("VER-" + UUID.randomUUID())
                        .build()
        );
        VerificationDocument document = documentRepository.save(
                VerificationDocument.builder()
                        .documentId("PAN-" + UUID.randomUUID().toString().substring(0, 8))
                        .verificationApplication(application)
                        .documentType(DocumentType.PAN)
                        .status(DocumentStatus.MANUAL_REVIEW)
                        .build()
        );
        PanVerificationRecord record = PanVerificationRecord.builder()
                .verificationDocument(document)
                .extractedPanNumber("AMNPG7909B")
                .extractedName("PRAKHAR GUPTA")
                .extractedFatherName("DINESH KUMAR GUPTA")
                .extractedDateOfBirth("14/09/1994")
                .registryMatched(true)
                .decision(DocumentStatus.VERIFIED)
                .decisionReason("Matched mock registry")
                .checkedAt(LocalDateTime.now())
                .build();

        PanVerificationRecord saved = panVerificationRecordRepository.saveAndFlush(record);

        assertNotNull(saved.getDocumentId());
        assertEquals(document.getDocumentId(), saved.getDocumentId());
        assertEquals("AMNPG7909B", panVerificationRecordRepository.findById(document.getDocumentId())
                .orElseThrow()
                .getExtractedPanNumber());
    }

    @Test
    void createsGstRecordWithDocumentIdDerivedByMapsId() {
        VerificationApplication application = applicationRepository.save(
                VerificationApplication.builder()
                        .authUserId(456L)
                        .applicantType(ApplicantType.RESTAURANT_OWNER)
                        .referenceId("VER-" + UUID.randomUUID())
                        .build()
        );
        VerificationDocument document = documentRepository.save(
                VerificationDocument.builder()
                        .documentId("GST-" + UUID.randomUUID().toString().substring(0, 8))
                        .verificationApplication(application)
                        .documentType(DocumentType.GST)
                        .status(DocumentStatus.VERIFIED)
                        .build()
        );
        GstVerificationRecord record = GstVerificationRecord.builder()
                .verificationDocument(document)
                .extractedGstNumber("27AAPFU0939F1ZV")
                .extractedLegalName("ACME FOODS PRIVATE LIMITED")
                .registryMatched(true)
                .decision(DocumentStatus.VERIFIED)
                .decisionReason("Matched mock registry")
                .checkedAt(LocalDateTime.now())
                .build();

        GstVerificationRecord saved = gstVerificationRecordRepository.saveAndFlush(record);

        assertNotNull(saved.getDocumentId());
        assertEquals(document.getDocumentId(), saved.getDocumentId());
        assertEquals("27AAPFU0939F1ZV", gstVerificationRecordRepository.findById(document.getDocumentId())
                .orElseThrow()
                .getExtractedGstNumber());
    }
}
