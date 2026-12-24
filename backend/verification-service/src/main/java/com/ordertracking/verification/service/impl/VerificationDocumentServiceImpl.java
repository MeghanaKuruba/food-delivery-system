package com.ordertracking.verification.service.impl;

import com.ordertracking.verification.dto.DocumentFile;
import com.ordertracking.verification.dto.SubmitVerificationDocumentRequest;
import com.ordertracking.verification.dto.VerificationDocumentResponse;
import com.ordertracking.verification.entity.*;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.exception.DuplicateVerificationDocumentException;
import com.ordertracking.verification.exception.VerificationApplicationNotFoundException;
import com.ordertracking.verification.exception.VerificationDocumentNotFoundException;
import com.ordertracking.verification.mapper.VerificationMapper;
import com.ordertracking.verification.repository.*;
import com.ordertracking.verification.service.DocumentStatusTransitionService;
import com.ordertracking.verification.service.VerificationApplicationStatusService;
import com.ordertracking.verification.service.VerificationApplicationValidationService;
import com.ordertracking.verification.service.VerificationDocumentService;
import com.ordertracking.verification.service.storage.DocumentFileValidationService;
import com.ordertracking.verification.service.storage.DocumentStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class VerificationDocumentServiceImpl implements VerificationDocumentService {

    private final VerificationApplicationRepository applicationRepository;

    private final VerificationDocumentRepository documentRepository;

    private final PanVerificationRecordRepository panVerificationRecordRepository;

    private final VehicleRcVerificationRecordRepository vehicleRcVerificationRecordRepository;

    private final GstVerificationRecordRepository gstVerificationRecordRepository;

    private final FssaiVerificationRecordRepository fssaiVerificationRecordRepository;

    private final VerificationMapper verificationMapper;

    private final DocumentStatusTransitionService documentStatusTransitionService;

    private final VerificationApplicationValidationService verificationApplicationValidationService;

    private final DocumentStorageService documentStorageService;

    private final VehicleInsuranceVerificationRecordRepository vehicleInsuranceVerificationRecordRepository;

    private final DrivingLicenseVerificationRecordRepository drivingLicenseVerificationRecordRepository;

    private final DocumentFileValidationService documentFileValidationService;

    private final VerificationApplicationStatusService applicationStatusService;

    /**
     * Submits a verification document for a specific application.
     *
     * @param applicationId The ID of the verification application.
     * @param request       The request containing document details and the file.
     * @return A response containing the submitted document's details.
     * @throws VerificationApplicationNotFoundException If the application does not exist.
     */
    @Override
    public VerificationDocumentResponse submitDocument(Long applicationId, SubmitVerificationDocumentRequest request) {

        log.info(
                "Submitting verification document. applicationId={}, documentType={}",
                applicationId,
                request.getDocumentType()
        );

        VerificationApplication application =
                applicationRepository.findById(applicationId)
                        .orElseThrow(() -> {

                            log.warn(
                                    "Verification application not found. applicationId={}",
                                    applicationId
                            );

                            return new VerificationApplicationNotFoundException("Verification application not found.");
                        });

        verificationApplicationValidationService.validateDocumentAllowedForApplicant(application, request.getDocumentType());

        validateDocumentTypeNotAlreadySubmitted(applicationId, request.getDocumentType());

        documentFileValidationService.validateAndDetectType(request.getDocument());

        VerificationDocument document =
                verificationMapper.toVerificationDocument(
                        request,
                        application
                );

//        document.setStatus(DocumentStatus.UPLOADED);

        String documentId = document.getDocumentId();

        String storageReference = null;

        try {

            storageReference = documentStorageService.store(
                            request.getDocument(),
                            documentId,
                            request.getDocumentType().name()
                    );

            document.setDocumentUrl(storageReference);

            VerificationDocument saved = documentRepository.save(document);

            log.info(
                    "Verification document submitted successfully. applicationId={}, documentId={}, documentType={}",
                    applicationId,
                    saved.getDocumentId(),
                    saved.getDocumentType()
            );

            return verificationMapper.toVerificationDocumentResponse(saved);

        } catch (RuntimeException exception) {

            log.error(
                    "Verification document submission failed. applicationId={}, documentId={}, documentType={}",
                    applicationId,
                    documentId,
                    request.getDocumentType(),
                    exception
            );

            if (storageReference != null) {

                documentStorageService.delete(storageReference);
            }

            throw exception;
        }
    }

    /**
     * Retrieves a verification document by its ID.
     *
     * @param documentId The ID of the verification document.
     * @return A response containing the document's details.
     * @throws VerificationDocumentNotFoundException If the document does not exist.
     */
    @Override
    @Transactional(readOnly = true)
    public VerificationDocumentResponse getDocument(String documentId) {

        log.debug("Fetching verification document. documentId={}", documentId);

        VerificationDocument document =
                documentRepository.findById(documentId)
                        .orElseThrow(() -> {

                            log.warn(
                                    "Verification document not found. documentId={}",
                                    documentId
                            );

                            return new VerificationDocumentNotFoundException(
                                    "Verification document not found."
                            );
                        });

        return toResponse(document);
    }

    /**
     * Retrieves all verification documents associated with a specific application.
     *
     * @param applicationId The ID of the verification application.
     * @return A list of responses containing the documents' details.
     * @throws VerificationApplicationNotFoundException If the application does not exist.
     */
    @Override
    @Transactional(readOnly = true)
    public List<VerificationDocumentResponse> getDocuments(Long applicationId) {

        log.debug(
                "Fetching verification documents. applicationId={}",
                applicationId
        );

        if (!applicationRepository.existsById(applicationId)) {

            log.warn(
                    "Verification application not found. applicationId={}",
                    applicationId
            );

            throw new VerificationApplicationNotFoundException(
                    "Verification application not found."
            );
        }

        List<VerificationDocument> documents =
                documentRepository
                        .findByVerificationApplicationId(applicationId);

        log.info(
                "Verification documents fetched. applicationId={}, count={}",
                applicationId,
                documents.size()
        );

        return documents
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Re-uploads (replaces) the file of an existing verification document.
     * The details are read from the new image by OCR when the application is submitted again.
     *
     * @param documentId The ID of the verification document to update.
     * @param document   The new document file to upload.
     * @return A response containing the updated document's details.
     * @throws VerificationDocumentNotFoundException If the document does not exist.
     * @throws IllegalStateException                  If the document cannot be re-uploaded in its current status.
     */
    @Override
    public VerificationDocumentResponse updateDocument(String documentId, MultipartFile document) {

        VerificationDocument existingDocument = documentRepository.findById(documentId)
                        .orElseThrow(() -> {

                            log.warn(
                                    "Verification document not found for update. documentId={}",
                                    documentId
                            );

                            return new VerificationDocumentNotFoundException(
                                    "Verification document not found."
                            );
                        });

        log.info(
                "Updating verification document. documentId={}, documentType={}",
                documentId,
                existingDocument.getDocumentType()
        );

        DocumentStatus currentStatus = existingDocument.getStatus();

        /*
         * A document can only be re-uploaded when
         * verification has explicitly requested it
         * or the document has expired. REJECTED is final.
         */
        if (currentStatus != DocumentStatus.REUPLOAD_REQUIRED
                && currentStatus != DocumentStatus.EXPIRED) {

            log.warn(
                    "Document update not allowed for current status. documentId={}, status={}",
                    documentId,
                    currentStatus
            );

            throw new IllegalStateException(
                    "Document can only be re-uploaded when its status is REUPLOAD_REQUIRED or EXPIRED. Current status: "
                            + currentStatus + "."
            );
        }

        /*
         * Validate the uploaded file using the same
         * validation pipeline used during initial submission.
         */
        documentFileValidationService.validateAndDetectType(document);

        String oldStorageReference =
                existingDocument.getDocumentUrl();

        String newStorageReference = null;

        try {

            /*
             * Store the new file first.
             *
             * We do this before changing the DB record so that
             * the existing document remains usable if storage fails.
             */
            newStorageReference = documentStorageService.store(document, documentId, existingDocument.getDocumentType().name());

            /*
             * Update the existing document record instead
             * of creating a new VerificationDocument.
             */
            existingDocument.setDocumentType(existingDocument.getDocumentType());

            existingDocument.setDocumentUrl(newStorageReference);

            /*
             * A re-uploaded document waits for the applicant to
             * submit the application again, like a new upload.
             */
            documentStatusTransitionService.transition(existingDocument, DocumentStatus.UPLOADED);

            existingDocument.setRejectionReason(null);

            existingDocument.setVerifiedAt(null);

            VerificationDocument saved =
                    documentRepository.save(existingDocument);

            panVerificationRecordRepository.deleteById(documentId);
            gstVerificationRecordRepository.deleteById(documentId);
            fssaiVerificationRecordRepository.deleteById(documentId);
            vehicleInsuranceVerificationRecordRepository.deleteById(documentId);
            vehicleRcVerificationRecordRepository.deleteById(documentId);
            drivingLicenseVerificationRecordRepository.deleteById(documentId);

            applicationStatusService.refreshStatus(saved.getVerificationApplication().getId());

            /*
             * Database update succeeded.
             *
             * The old file is now no longer required.
             */
            if (oldStorageReference != null && !oldStorageReference.equals(newStorageReference)) {

                documentStorageService.delete(oldStorageReference);
            }

            log.info(
                    "Verification document updated successfully. documentId={}, status={}",
                    saved.getDocumentId(),
                    saved.getStatus()
            );

            return verificationMapper.toVerificationDocumentResponse(saved);

        } catch (RuntimeException exception) {

            /*
             * If a new file was stored but the DB update failed,
             * remove the newly stored file to avoid orphaned files.
             */
            if (newStorageReference != null) {

                log.warn(
                        "Cleaning up newly stored document after update failure. documentId={}",
                        documentId
                );

                documentStorageService.delete(
                        newStorageReference
                );
            }

            log.error(
                    "Failed to update verification document. documentId={}",
                    documentId,
                    exception
            );

            throw exception;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentFile getDocumentFile(String documentId) {

        VerificationDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new VerificationDocumentNotFoundException(
                        "Verification document not found."
                ));

        String storageReference = document.getDocumentUrl();
        String extension = storageReference == null || !storageReference.contains(".")
                ? ""
                : storageReference.substring(storageReference.lastIndexOf('.')).toLowerCase();

        MediaType contentType = switch (extension) {
            case ".png" -> MediaType.IMAGE_PNG;
            case ".jpg", ".jpeg" -> MediaType.IMAGE_JPEG;
            case ".pdf" -> MediaType.APPLICATION_PDF;
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };

        return new DocumentFile(
                documentStorageService.load(storageReference),
                contentType,
                documentId + extension
        );
    }

    /**
     * Validates that a document of the specified type has not already been submitted for the given application.
     *
     * @param applicationId The ID of the verification application.
     * @param documentType  The type of the document being submitted.
     * @throws DuplicateVerificationDocumentException If a document of the same type has already been submitted for this application.
     */
    private void validateDocumentTypeNotAlreadySubmitted(Long applicationId, DocumentType documentType) {

        boolean alreadySubmitted =
                documentRepository.existsByVerificationApplicationIdAndDocumentType(
                        applicationId,
                        documentType
                );

        if (alreadySubmitted) {
            log.warn(
                    "Document type already submitted. applicationId={}, documentType={}",
                    applicationId,
                    documentType
            );

            throw new DuplicateVerificationDocumentException(
                    "Document type " + documentType + " has already been submitted."
            );
        }
    }



    private VerificationDocumentResponse toResponse(VerificationDocument document) {

        if (document.getDocumentType() == DocumentType.PAN) {
            return panVerificationRecordRepository.findById(document.getDocumentId())
                    .map(record -> verificationMapper.toVerificationDocumentResponse(
                            document,
                            toExtractedData(record)
                    ))
                    .orElseGet(() -> verificationMapper.toVerificationDocumentResponse(document));
        }

        if (document.getDocumentType() == DocumentType.GST) {
            return gstVerificationRecordRepository.findById(document.getDocumentId())
                    .map(record -> verificationMapper.toVerificationDocumentResponse(
                            document,
                            toGstExtractedData(record)
                    ))
                    .orElseGet(() -> verificationMapper.toVerificationDocumentResponse(document));
        }

        if (document.getDocumentType() == DocumentType.FSSAI) {
            return fssaiVerificationRecordRepository.findById(document.getDocumentId())
                    .map(record -> verificationMapper.toVerificationDocumentResponse(
                            document,
                            toFssaiExtractedData(record)
                    ))
                    .orElseGet(() -> verificationMapper.toVerificationDocumentResponse(document));
        }

        if (document.getDocumentType() == DocumentType.VEHICLE_INSURANCE) {
            return vehicleInsuranceVerificationRecordRepository
                    .findById(document.getDocumentId())
                    .map(record -> verificationMapper.toVerificationDocumentResponse(
                            document,
                            toVehicleInsuranceExtractedData(record)
                    ))
                    .orElseGet(() -> verificationMapper.toVerificationDocumentResponse(document));
        }

        if (document.getDocumentType() == DocumentType.VEHICLE_RC) {
            return vehicleRcVerificationRecordRepository
                    .findById(document.getDocumentId())
                    .map(record -> verificationMapper.toVerificationDocumentResponse(
                            document,
                            toVehicleRcExtractedData(record)
                    ))
                    .orElseGet(() -> verificationMapper.toVerificationDocumentResponse(document));
        }

        if (document.getDocumentType() == DocumentType.DRIVING_LICENSE) {
            return drivingLicenseVerificationRecordRepository
                    .findById(document.getDocumentId())
                    .map(record -> verificationMapper.toVerificationDocumentResponse(
                            document,
                            toDrivingLicenseExtractedData(record)
                    ))
                    .orElseGet(() -> verificationMapper.toVerificationDocumentResponse(document));
        }

        return verificationMapper.toVerificationDocumentResponse(document);
    }

    private Map<String, Object> toDrivingLicenseExtractedData(DrivingLicenseVerificationRecord record) {
        Map<String, Object> data = new HashMap<>();

        putIfPresent(data, "dlNumber", record.getExtractedDlNumber());
        putIfPresent(data, "name", record.getExtractedName());
        putIfPresent(data, "dateOfBirth", record.getExtractedDateOfBirth());
        putIfPresent(data, "address", record.getExtractedAddress());
        putIfPresent(data, "authorisationToDrive", record.getExtractedAuthorisationToDrive());
        putIfPresent(data, "validFrom", record.getExtractedValidFrom());
        putIfPresent(data, "validTo", record.getExtractedValidTo());

        return data;
    }

    private Map<String, Object> toGstExtractedData(GstVerificationRecord record) {

        Map<String, Object> data = new HashMap<>();

        putIfPresent(data, "gstNumber", record.getExtractedGstNumber());
        putIfPresent(data, "legalName", record.getExtractedLegalName());
        putIfPresent(data, "tradeName", record.getExtractedTradeName());
        putIfPresent(data, "businessAddress", record.getExtractedBusinessAddress());

        return data;
    }

    private Map<String, Object> toFssaiExtractedData(
            FssaiVerificationRecord record
    ) {
        Map<String, Object> data = new HashMap<>();

        putIfPresent(data, "licenseNumber", record.getExtractedLicenseNumber());
        putIfPresent(data, "businessName", record.getExtractedBusinessName());
        putIfPresent(data, "premisesAddress", record.getExtractedPremisesAddress());
        putIfPresent(data, "kindOfBusiness", record.getExtractedKindOfBusiness());
        putIfPresent(data, "licenseCategory", record.getExtractedLicenseCategory());
        putIfPresent(data, "issuedDate", record.getExtractedIssuedDate());
        putIfPresent(data, "validUntil", record.getExtractedValidUntil());

        return data;
    }

    private Map<String, Object> toVehicleRcExtractedData(VehicleRcVerificationRecord record) {
        Map<String, Object> data = new HashMap<>();

        putIfPresent(data, "registrationNumber", record.getExtractedRegistrationNumber());
        putIfPresent(data, "ownerName", record.getExtractedOwnerName());
        putIfPresent(data, "vehicleClass", record.getExtractedVehicleClass());
        putIfPresent(data, "fuelType", record.getExtractedFuelType());
        putIfPresent(data, "manufacturer", record.getExtractedManufacturer());
        putIfPresent(data, "model", record.getExtractedModel());
        putIfPresent(data, "chassisNumber", record.getExtractedChassisNumber());
        putIfPresent(data, "engineNumber", record.getExtractedEngineNumber());

        return data;
    }

        private Map<String, Object> toExtractedData(PanVerificationRecord record) {
                Map<String, Object> data = new HashMap<>();
                putIfPresent(data, "panNumber", record.getExtractedPanNumber());
                putIfPresent(data, "name", record.getExtractedName());
                putIfPresent(data, "fatherName", record.getExtractedFatherName());
                putIfPresent(data, "dateOfBirth", record.getExtractedDateOfBirth());
                return data;
        }

        private void putIfPresent(Map<String, Object> values, String key, Object value) {
                if (value != null) {
                        values.put(key, value);
                }
        }

    /**
     * Masks a document number for logging purposes, showing only the last 4 characters.
     *
     * @param documentNumber The document number to mask.
     * @return A masked version of the document number.
     */
    private String maskDocumentNumber(String documentNumber) {

        if (documentNumber == null || documentNumber.length() <= 4) {
            return "****";
        }

        return "****" + documentNumber.substring(documentNumber.length() - 4);
    }

    private Map<String, Object> toVehicleInsuranceExtractedData(
            VehicleInsuranceVerificationRecord record
    ) {
        Map<String, Object> data = new HashMap<>();

        putIfPresent(data, "policyNumber", record.getExtractedPolicyNumber());
        putIfPresent(data, "registrationNumber", record.getExtractedRegistrationNumber());
        putIfPresent(data, "ownerName", record.getExtractedOwnerName());
        putIfPresent(data, "insuranceCompany", record.getExtractedInsuranceCompany());
        putIfPresent(data, "insuranceValidUntil", record.getExtractedInsuranceValidUntil());
        putIfPresent(data, "vehicleModel", record.getExtractedVehicleModel());
        putIfPresent(data, "fuelType", record.getExtractedFuelType());
        putIfPresent(data, "chassisNumber", record.getExtractedChassisNumber());
        putIfPresent(data, "engineNumber", record.getExtractedEngineNumber());

        return data;
    }
}