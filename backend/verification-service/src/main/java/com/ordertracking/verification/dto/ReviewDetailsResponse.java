package com.ordertracking.verification.dto;

import com.ordertracking.verification.enums.ApplicantType;

import java.util.List;
import java.util.Map;

/**
 * Everything a reviewer needs on one screen: the document (with OCR-extracted data),
 * a link to the uploaded file, the mock registry record and a field-by-field comparison.
 */
public record ReviewDetailsResponse(
        VerificationDocumentResponse document,
        Long applicationId,
        String applicationReferenceId,
        ApplicantType applicantType,
        Long authUserId,
        String fileUrl,
        boolean registryRecordFound,
        Map<String, Object> registryRecord,
        List<FieldComparison> comparison
) {

    /**
     * @param match true / false when both values are present, null when one side is missing
     */
    public record FieldComparison(String field, Object extractedValue, Object registryValue, Boolean match) {
    }
}
