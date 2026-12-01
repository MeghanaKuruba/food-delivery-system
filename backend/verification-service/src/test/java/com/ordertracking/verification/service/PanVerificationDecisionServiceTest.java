package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.dto.VerificationResult;
import com.ordertracking.verification.entity.MockPanRegistryRecord;
import com.ordertracking.verification.enums.DocumentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PanVerificationDecisionServiceTest {

    private static final String PAN = "AMNPG7909B";
    private static final LocalDate DOB = LocalDate.of(1994, 9, 14);

    @Mock
    private MockPanRegistryService mockPanRegistryService;

    @InjectMocks
    private PanVerificationDecisionService decisionService;

    @Test
    void verifiesWhenOcrFieldsMatchMockRegistry() {
        Map<String, Object> extracted = extracted("AMNPG7909B", "Prakhar Gupta", "Dinesh Kumar Gupta", "14/09/1994");
        when(mockPanRegistryService.findByPanNumber(PAN)).thenReturn(Optional.of(registryRecord()));

        VerificationResult result = decisionService.decide(OcrResult.success("PAN text", extracted));

        assertEquals(DocumentStatus.VERIFIED, result.status());
        assertEquals(extracted, result.extractedData());
    }

    @Test
    void requestsReuploadWhenPanNumberIsMalformed() {
        VerificationResult result = decisionService.decide(
                OcrResult.success("PAN text", extracted("NOT-A-PAN", "Prakhar Gupta", "Dinesh Kumar Gupta", "14/09/1994"))
        );

        assertEquals(DocumentStatus.REUPLOAD_REQUIRED, result.status());
    }

    @Test
    void requestsManualReviewWhenIdentityFieldsAreMissing() {
        VerificationResult result = decisionService.decide(
                OcrResult.success("PAN text", Map.of("panNumber", PAN))
        );

        assertEquals(DocumentStatus.MANUAL_REVIEW, result.status());
    }

    @Test
    void requestsManualReviewWhenMockRegistryHasNoRecord() {
        when(mockPanRegistryService.findByPanNumber(PAN)).thenReturn(Optional.empty());

        VerificationResult result = decisionService.decide(
                OcrResult.success("PAN text", extracted(PAN, "PRAKHAR GUPTA", "DINESH KUMAR GUPTA", "14/09/1994"))
        );

        assertEquals(DocumentStatus.MANUAL_REVIEW, result.status());
        assertEquals("No matching record was found in the mock PAN registry. Manual review is required.", result.reason());
    }

    @Test
    void requestsManualReviewWhenRegistryIdentityDoesNotMatch() {
        MockPanRegistryRecord registry = registryRecord();
        registry.setFatherName("Different Person");
        when(mockPanRegistryService.findByPanNumber(PAN)).thenReturn(Optional.of(registry));

        VerificationResult result = decisionService.decide(
                OcrResult.success("PAN text", extracted(PAN, "PRAKHAR GUPTA", "DINESH KUMAR GUPTA", "14/09/1994"))
        );

        assertEquals(DocumentStatus.MANUAL_REVIEW, result.status());
        assertEquals("Extracted PAN details do not match the mock registry record. Manual review is required.", result.reason());
    }

    private MockPanRegistryRecord registryRecord() {
        return MockPanRegistryRecord.builder()
                .panNumber(PAN)
                .fullName("PRAKHAR GUPTA")
                .fatherName("DINESH KUMAR GUPTA")
                .dateOfBirth(DOB)
                .build();
    }

    private Map<String, Object> extracted(String pan, String name, String fatherName, String dateOfBirth) {
        return Map.of(
                "panNumber", pan,
                "name", name,
                "fatherName", fatherName,
                "dateOfBirth", dateOfBirth
        );
    }
}
