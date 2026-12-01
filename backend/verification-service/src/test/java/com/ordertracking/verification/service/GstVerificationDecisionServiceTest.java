package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.dto.VerificationResult;
import com.ordertracking.verification.entity.MockGstRegistryRecord;
import com.ordertracking.verification.enums.DocumentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GstVerificationDecisionServiceTest {

    private static final String GSTIN = "27AAPFU0939F1ZV";
    private static final String LEGAL_NAME = "ACME FOODS PRIVATE LIMITED";

    @Mock
    private MockGstRegistryService registryService;

    @InjectMocks
    private GstVerificationDecisionService decisionService;

    @Test
    void verifiesWhenExtractedGstinAndLegalNameMatchRegistry() {
        when(registryService.findByGstNumber(GSTIN)).thenReturn(Optional.of(registryRecord()));

        VerificationResult result = decisionService.decide(OcrResult.success("GST document", extracted(GSTIN, "Acme Foods Private Limited")));

        assertEquals(DocumentStatus.VERIFIED, result.status());
    }

    @Test
    void requestsReuploadForMalformedGstin() {
        VerificationResult result = decisionService.decide(
                OcrResult.success("GST document", extracted("INVALID", LEGAL_NAME))
        );

        assertEquals(DocumentStatus.REUPLOAD_REQUIRED, result.status());
    }

    @Test
    void requestsManualReviewWhenLegalNameIsMissing() {
        VerificationResult result = decisionService.decide(
                OcrResult.success("GST document", Map.of("gstNumber", GSTIN))
        );

        assertEquals(DocumentStatus.MANUAL_REVIEW, result.status());
    }

    @Test
    void requestsManualReviewWhenRegistryRecordIsMissing() {
        when(registryService.findByGstNumber(GSTIN)).thenReturn(Optional.empty());

        VerificationResult result = decisionService.decide(
                OcrResult.success("GST document", extracted(GSTIN, LEGAL_NAME))
        );

        assertEquals(DocumentStatus.MANUAL_REVIEW, result.status());
    }

    @Test
    void requestsManualReviewWhenLegalNameDoesNotMatchRegistry() {
        when(registryService.findByGstNumber(GSTIN)).thenReturn(Optional.of(registryRecord()));

        VerificationResult result = decisionService.decide(
                OcrResult.success("GST document", extracted(GSTIN, "Different Company"))
        );

        assertEquals(DocumentStatus.MANUAL_REVIEW, result.status());
    }

    private MockGstRegistryRecord registryRecord() {
        return MockGstRegistryRecord.builder()
                .gstNumber(GSTIN)
                .legalName(LEGAL_NAME)
                .tradeName("ACME FOODS")
                .businessAddress("Mumbai")
                .build();
    }

    private Map<String, Object> extracted(String gstNumber, String legalName) {
        return Map.of(
                "gstNumber", gstNumber,
                "legalName", legalName,
                "tradeName", "ACME FOODS",
                "businessAddress", "Mumbai"
        );
    }
}
