package com.ordertracking.verification.service;

import com.ordertracking.verification.config.VerificationDocumentRequirement;
import com.ordertracking.verification.entity.VerificationApplication;
import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.enums.VerificationStatus;
import com.ordertracking.verification.repository.VerificationApplicationRepository;
import com.ordertracking.verification.repository.VerificationDocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class VerificationApplicationStatusService {

    private final VerificationApplicationRepository applicationRepository;
    private final VerificationDocumentRepository documentRepository;

    @Transactional
    public VerificationApplication refreshStatus(Long applicationId) {
        VerificationApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalStateException("Verification application not found."));
        List<VerificationDocument> documents =
                documentRepository.findByVerificationApplicationId(applicationId);

        application.setStatus(determineStatus(application.getApplicantType(), documents));
        return applicationRepository.save(application);
    }

    VerificationStatus determineStatus(
            com.ordertracking.verification.enums.ApplicantType applicantType,
            List<VerificationDocument> documents) {

        if (documents.stream().anyMatch(document -> document.getStatus() == DocumentStatus.REJECTED)) {
            return VerificationStatus.REJECTED;
        }
        if (documents.stream().anyMatch(document -> document.getStatus() == DocumentStatus.REUPLOAD_REQUIRED
                || document.getStatus() == DocumentStatus.INVALID
                || document.getStatus() == DocumentStatus.EXPIRED
                || document.getStatus() == DocumentStatus.MISMATCH)) {
            return VerificationStatus.ACTION_REQUIRED;
        }
        if (documents.stream().anyMatch(document -> document.getStatus() == DocumentStatus.MANUAL_REVIEW)) {
            return VerificationStatus.MANUAL_REVIEW;
        }
        if (documents.stream().anyMatch(document -> document.getStatus() == DocumentStatus.UNDER_REVIEW)) {
            return VerificationStatus.UNDER_REVIEW;
        }

        Set<DocumentType> requiredTypes = VerificationDocumentRequirement.getRequiredDocuments(applicantType);
        Map<DocumentType, DocumentStatus> statusByType = new EnumMap<>(DocumentType.class);
        documents.forEach(document -> statusByType.put(document.getDocumentType(), document.getStatus()));

        boolean allRequiredVerified = requiredTypes.stream()
                .allMatch(type -> statusByType.get(type) == DocumentStatus.VERIFIED);
        return allRequiredVerified ? VerificationStatus.VERIFIED : VerificationStatus.PENDING;
    }
}