package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.dto.VerificationResult;
import com.ordertracking.verification.entity.MockPanRegistryRecord;
import com.ordertracking.verification.enums.DocumentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class PanVerificationDecisionService {

    private static final Pattern PAN_NUMBER_PATTERN = Pattern.compile("^[A-Z]{5}[0-9]{4}[A-Z]$");

    private final MockPanRegistryService mockPanRegistryService;

    public VerificationResult decide(OcrResult ocrResult) {
        Map<String, Object> extractedData = ocrResult.extractedData();
        String extractedPan = value(extractedData, "panNumber").toUpperCase(Locale.ROOT);

        if (!PAN_NUMBER_PATTERN.matcher(extractedPan).matches()) {
            return result(
                    DocumentStatus.REUPLOAD_REQUIRED,
                    "PAN number is missing or does not match the expected format. Please upload a clearer PAN document.",
                    extractedData
            );
        }

        String extractedName = value(extractedData, "name");
        String extractedFatherName = value(extractedData, "fatherName");
        String extractedDobText = value(extractedData, "dateOfBirth");
        if (extractedName.isBlank() || extractedFatherName.isBlank() || extractedDobText.isBlank()) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "PAN number was extracted, but one or more identity fields were missing. Manual review is required.",
                    extractedData
            );
        }

        LocalDate extractedDob;
        try {
            extractedDob = PanIdentityNormalizer.parseDate(extractedDobText);
        } catch (IllegalArgumentException exception) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "OCR returned an unreadable date of birth. Manual review is required.",
                    extractedData
            );
        }

        MockPanRegistryRecord registryRecord = mockPanRegistryService
                .findByPanNumber(extractedPan)
                .orElse(null);
        if (registryRecord == null) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "No matching record was found in the mock PAN registry. Manual review is required.",
                    extractedData
            );
        }

        boolean registryMatches = sameText(extractedPan, registryRecord.getPanNumber())
                && sameText(extractedName, registryRecord.getFullName())
                && sameText(extractedFatherName, registryRecord.getFatherName())
                && extractedDob.equals(registryRecord.getDateOfBirth());
        if (!registryMatches) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "Extracted PAN details do not match the mock registry record. Manual review is required.",
                    extractedData
            );
        }

        return result(
                DocumentStatus.VERIFIED,
            "PAN format is valid and extracted details match the mock registry.",
                extractedData
        );
    }

    private VerificationResult result(DocumentStatus status, String reason, Map<String, Object> extractedData) {
        return new VerificationResult(status, reason, extractedData);
    }

    private String value(Map<String, Object> data, String field) {
        Object value = data == null ? null : data.get(field);
        return value == null ? "" : value.toString().trim();
    }

    private boolean sameText(String left, String right) {
        return PanIdentityNormalizer.normalizeName(left)
                .equals(PanIdentityNormalizer.normalizeName(right));
    }
}