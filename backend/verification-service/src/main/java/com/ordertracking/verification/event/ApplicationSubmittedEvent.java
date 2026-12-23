package com.ordertracking.verification.event;

import java.util.List;

/**
 * Published when an applicant submits a verification application.
 * Carries the documents that moved to UNDER_REVIEW and must be verified.
 */
public record ApplicationSubmittedEvent(Long applicationId, List<String> documentIds) {
}
