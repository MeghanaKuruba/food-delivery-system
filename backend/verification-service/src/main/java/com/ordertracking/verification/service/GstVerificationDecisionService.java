package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.dto.VerificationResult;
import com.ordertracking.verification.entity.MockGstRegistryRecord;
import com.ordertracking.verification.enums.DocumentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class GstVerificationDecisionService {

    private static final Pattern GSTIN_PATTERN = Pattern.compile(
            "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][A-Z0-9]Z[A-Z0-9]$"
    );

    private final MockGstRegistryService mockGstRegistryService;

    public VerificationResult decide(OcrResult ocrResult) {
        Map<String, Object> extractedData = ocrResult.extractedData();
        String gstNumber = value(extractedData, "gstNumber").toUpperCase(Locale.ROOT);

        if (!GSTIN_PATTERN.matcher(gstNumber).matches()) {
            return result(
                    DocumentStatus.REUPLOAD_REQUIRED,
                    "GSTIN is missing or does not match the expected format. Please upload a clearer GST document.",
                    extractedData
            );
        }

        String extractedLegalName = value(extractedData, "legalName");
        if (extractedLegalName.isBlank()) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "GSTIN was extracted but legal name is missing. Manual review is required.",
                    extractedData
            );
        }

        MockGstRegistryRecord registry = mockGstRegistryService.findByGstNumber(gstNumber).orElse(null);
        if (registry == null) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "No matching record was found in the mock GST registry. Manual review is required.",
                    extractedData
            );
        }

        if (!normalize(extractedLegalName).equals(normalize(registry.getLegalName()))) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "Extracted GST legal name does not match the mock registry record. Manual review is required.",
                    extractedData
            );
        }

        return result(
                DocumentStatus.VERIFIED,
                "GSTIN format is valid and extracted legal name matches the mock registry.",
                extractedData
        );
    }

    private VerificationResult result(DocumentStatus status, String reason, Map<String, Object> data) {
        return new VerificationResult(status, reason, data);
    }

    private String value(Map<String, Object> data, String field) {
        Object value = data == null ? null : data.get(field);
        return value == null ? "" : value.toString().trim();
    }

    private String normalize(String value) {
        return value.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }
}
