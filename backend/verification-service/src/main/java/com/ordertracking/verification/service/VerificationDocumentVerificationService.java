package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.VerificationDocumentResponse;
import com.ordertracking.verification.enums.DocumentStatus;

public interface VerificationDocumentVerificationService {

    VerificationDocumentResponse verifyDocument(String documentId);

    VerificationDocumentResponse resolveManualReview(String documentId, DocumentStatus decision, String reason);

    void verifyDocuments(Long applicationId);
}