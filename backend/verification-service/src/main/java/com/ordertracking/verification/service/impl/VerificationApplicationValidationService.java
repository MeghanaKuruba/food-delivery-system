package com.ordertracking.verification.service;

import com.ordertracking.verification.config.VerificationDocumentRequirement;
import com.ordertracking.verification.entity.VerificationApplication;
import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.ApplicantType;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.enums.VerificationStatus;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class VerificationApplicationValidationService {

    private static final Set<DocumentStatus> REUPLOAD_STATUSES = EnumSet.of(
            DocumentStatus.REUPLOAD_REQUIRED,
            DocumentStatus.EXPIRED,
            DocumentStatus.INVALID,
            DocumentStatus.MISMATCH
    );

    public void validateRequiredDocuments(VerificationApplication application) {

        Set<DocumentType> requiredDocuments =
                VerificationDocumentRequirement.getRequiredDocuments(
                        application.getApplicantType()
                );

        Set<DocumentType> submittedDocuments =
                application.getDocuments()
                        .stream()
                        .map(VerificationDocument::getDocumentType)
                        .collect(Collectors.toSet());

        Set<DocumentType> missingDocuments =
                EnumSet.copyOf(requiredDocuments);

        missingDocuments.removeAll(submittedDocuments);

        if (!missingDocuments.isEmpty()) {
            throw new IllegalStateException(
                    "Required verification documents are missing: "
                            + missingDocuments
            );
        }
    }

    public void validateDocumentAllowedForApplicant(VerificationApplication application, DocumentType documentType) {

        Set<DocumentType> allowedDocuments = VerificationDocumentRequirement.getRequiredDocuments(application.getApplicantType());

        if (!allowedDocuments.contains(documentType)) {

            throw new IllegalStateException(
                    "Document type "
                            + documentType
                            + " is not required for applicant type "
                            + application.getApplicantType()
            );
        }
    }

    public void validateApplicationCanBeSubmitted(VerificationApplication application) {

        if (application.getStatus() == VerificationStatus.REJECTED) {
            throw new IllegalStateException(
                    "Verification application has been rejected and cannot be resubmitted."
            );
        }

        if (application.getStatus() == VerificationStatus.VERIFIED) {
            throw new IllegalStateException(
                    "Verification application is already verified."
            );
        }

        Set<DocumentType> documentsToReupload =
                application.getDocuments()
                        .stream()
                        .filter(document -> REUPLOAD_STATUSES.contains(document.getStatus()))
                        .map(VerificationDocument::getDocumentType)
                        .collect(Collectors.toSet());

        if (!documentsToReupload.isEmpty()) {
            throw new IllegalStateException(
                    "Please re-upload the following documents before submitting: "
                            + documentsToReupload
            );
        }

        /*
         * Only newly uploaded or re-uploaded documents are verified on submit.
         * This also blocks a second submit while verification is still running.
         */
        boolean hasNewDocuments =
                application.getDocuments()
                        .stream()
                        .anyMatch(document -> document.getStatus() == DocumentStatus.UPLOADED);

        if (!hasNewDocuments) {
            throw new IllegalStateException(
                    "There are no new documents to submit. Upload or re-upload documents first."
            );
        }
    }
}