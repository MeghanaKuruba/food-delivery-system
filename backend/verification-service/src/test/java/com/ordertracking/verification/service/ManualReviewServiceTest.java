package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.ReviewDetailsResponse;
import com.ordertracking.verification.dto.ReviewDetailsResponse.FieldComparison;
import com.ordertracking.verification.dto.VerificationDocumentResponse;
import com.ordertracking.verification.entity.MockPanRegistryRecord;
import com.ordertracking.verification.entity.VerificationApplication;
import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.ApplicantType;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.repository.VerificationDocumentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ManualReviewServiceTest {

    @Mock
    private VerificationDocumentRepository documentRepository;

    @Mock
    private VerificationDocumentService verificationDocumentService;

    @Mock
    private MockPanRegistryService panRegistryService;

    @Mock
    private MockGstRegistryService gstRegistryService;

    @Mock
    private MockFssaiRegistryService fssaiRegistryService;

    @Mock
    private MockVehicleRcRegistryService vehicleRcRegistryService;

    @Mock
    private MockVehicleInsuranceRegistryService vehicleInsuranceRegistryService;

    @Mock
    private MockDrivingLicenseRegistryService drivingLicenseRegistryService;

    @InjectMocks
    private ManualReviewService manualReviewService;

    @Test
    void reviewDetailsCompareExtractedPanFieldsWithRegistry() {
        VerificationDocument document = VerificationDocument.builder()
                .documentId("PAN-1")
                .documentType(DocumentType.PAN)
                .status(DocumentStatus.MANUAL_REVIEW)
                .verificationApplication(VerificationApplication.builder()
                        .id(5L)
                        .referenceId("VER-ABC")
                        .applicantType(ApplicantType.RESTAURANT_OWNER)
                        .authUserId(42L)
                        .build())
                .build();
        VerificationDocumentResponse response = VerificationDocumentResponse.builder()
                .documentId("PAN-1")
                .status(DocumentStatus.MANUAL_REVIEW)
                .extractedData(Map.of(
                        "panNumber", "ABCDE1234F",
                        "name", "Ravi  Kumar",
                        "fatherName", "Someone Else",
                        "dateOfBirth", "18/05/1990"
                ))
                .build();

        when(documentRepository.findById("PAN-1")).thenReturn(Optional.of(document));
        when(verificationDocumentService.getDocument("PAN-1")).thenReturn(response);
        when(panRegistryService.findByPanNumber("ABCDE1234F")).thenReturn(Optional.of(
                MockPanRegistryRecord.builder()
                        .panNumber("ABCDE1234F")
                        .fullName("RAVI KUMAR")
                        .fatherName("SURESH KUMAR")
                        .dateOfBirth(LocalDate.of(1990, 5, 18))
                        .build()
        ));

        ReviewDetailsResponse details = manualReviewService.getReviewDetails("PAN-1");

        assertTrue(details.registryRecordFound());
        assertEquals("/verifications/documents/PAN-1/file", details.fileUrl());
        assertEquals(ApplicantType.RESTAURANT_OWNER, details.applicantType());
        assertTrue(field(details, "panNumber").match());
        assertTrue(field(details, "name").match());
        assertTrue(field(details, "dateOfBirth").match());
        assertFalse(field(details, "fatherName").match());
    }

    @Test
    void reviewDetailsShowNoRegistryRecordWhenNumberIsNotFound() {
        VerificationDocument document = VerificationDocument.builder()
                .documentId("PAN-2")
                .documentType(DocumentType.PAN)
                .status(DocumentStatus.MANUAL_REVIEW)
                .verificationApplication(VerificationApplication.builder().id(6L).build())
                .build();

        when(documentRepository.findById("PAN-2")).thenReturn(Optional.of(document));
        when(verificationDocumentService.getDocument("PAN-2")).thenReturn(VerificationDocumentResponse.builder()
                .extractedData(Map.of("panNumber", "ZZZZZ9999Z"))
                .build());
        when(panRegistryService.findByPanNumber("ZZZZZ9999Z")).thenReturn(Optional.empty());

        ReviewDetailsResponse details = manualReviewService.getReviewDetails("PAN-2");

        assertFalse(details.registryRecordFound());
        assertNull(field(details, "panNumber").match());
    }

    private FieldComparison field(ReviewDetailsResponse details, String name) {
        return details.comparison().stream()
                .filter(comparison -> comparison.field().equals(name))
                .findFirst()
                .orElseThrow();
    }
}
