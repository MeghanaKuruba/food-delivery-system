package com.ordertracking.verification.dto;

import com.ordertracking.verification.enums.ApplicantType;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;

import java.time.LocalDateTime;

public record ReviewQueueItemResponse(
        String documentId,
        DocumentType documentType,
        DocumentStatus status,
        String reason,
        boolean stuck,
        Long applicationId,
        String applicationReferenceId,
        ApplicantType applicantType,
        Long authUserId,
        LocalDateTime uploadedAt,
        LocalDateTime waitingSince,
        long waitingMinutes
) {
}
