package com.ordertracking.verification.service.impl;

import com.ordertracking.verification.dto.VerificationDocumentResponse;
import com.ordertracking.verification.dto.VerificationResult;
import com.ordertracking.verification.entity.*;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.exception.VerificationDocumentNotFoundException;
import com.ordertracking.verification.mapper.VerificationMapper;
import com.ordertracking.verification.repository.*;
import com.ordertracking.verification.service.DocumentStatusTransitionService;
import com.ordertracking.verification.service.VerificationApplicationStatusService;
import com.ordertracking.verification.service.VerificationDocumentVerificationService;
import com.ordertracking.verification.service.VerificationEngine;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class VerificationDocumentVerificationServiceImpl implements VerificationDocumentVerificationService {

    private final VerificationDocumentRepository documentRepository;

    private final PanVerificationRecordRepository panVerificationRecordRepository;

    private final GstVerificationRecordRepository gstVerificationRecordRepository;

    private final VehicleRcVerificationRecordRepository vehicleRcVerificationRecordRepository;

    private final VerificationApplicationStatusService applicationStatusService;

    private final FssaiVerificationRecordRepository fssaiVerificationRecordRepository;

    private final DocumentStatusTransitionService documentStatusTransitionService;

    private final VehicleInsuranceVerificationRecordRepository vehicleInsuranceVerificationRecordRepository;

    private final DrivingLicenseVerificationRecordRepository drivingLicenseVerificationRecordRepository;

    private final VerificationEngine verificationEngine;

    private final VerificationMapper mapper;


    @Override
    @Transactional
    public void verifyDocuments(Long applicationId) {

        log.info(
                "Starting verification for application. applicationId={}",
                applicationId
        );

        List<VerificationDocument> documents =
                documentRepository.findByVerificationApplicationId(
                        applicationId
                );

        if (documents.isEmpty()) {

            log.warn(
                    "No documents found for verification application. applicationId={}",
                    applicationId
            );

            throw new IllegalStateException(
                    "No verification documents found."
            );
        }

        for (VerificationDocument document : documents) {
                        if (isProcessable(document.getStatus())) {
                                verifyDocument(document.getDocumentId());
                        }
        }

                applicationStatusService.refreshStatus(applicationId);

        log.info(
                "Document verification processing completed. applicationId={}",
                applicationId
        );
    }

    @Override
    @Transactional
    public VerificationDocumentResponse verifyDocument(String documentId) {

        log.info(
                "Starting document verification. documentId={}",
                documentId
        );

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

        if (document.getStatus() == DocumentStatus.VERIFIED
                || document.getStatus() == DocumentStatus.MANUAL_REVIEW
                || document.getStatus() == DocumentStatus.REJECTED) {
            return toResponse(document);
        }


        if (!isProcessable(document.getStatus())) {
            throw new IllegalStateException(
                    "Document cannot be verified from status " + document.getStatus() + "."
            );
        }


        /*
         * Verification starts here.
         *
         * UPLOADED means the document was successfully
         * uploaded and stored.
         *
         * UNDER_REVIEW means verification processing
         * has started.
         */
        documentStatusTransitionService.transition(document, DocumentStatus.UNDER_REVIEW);


        /*
         * Persist the workflow state before running
         * the verification engine.
         */
        documentRepository.save(document);

        /*
         * Run the verification engine.
         */
        VerificationResult result = verificationEngine.verify(document);

        /*
         * Apply the result through the centralized
         * status transition rules.
         */
        documentStatusTransitionService.transition(document, result.status());

        document.setRejectionReason(result.reason());


        if (result.status() == DocumentStatus.VERIFIED) {
            document.setVerifiedAt(LocalDateTime.now());
        } else {
            document.setVerifiedAt(null);
        }

        VerificationDocument saved = documentRepository.save(document);

        if (saved.getDocumentType() == DocumentType.PAN) {
            savePanVerificationRecord(saved, result);
        }
        if (saved.getDocumentType() == DocumentType.GST) {
            saveGstVerificationRecord(saved, result);
        }

        if (saved.getDocumentType() == DocumentType.FSSAI) {
            saveFssaiVerificationRecord(saved, result);
        }

        if (saved.getDocumentType() == DocumentType.VEHICLE_INSURANCE) {
            saveVehicleInsuranceVerificationRecord(saved, result);
        }

        if (saved.getDocumentType() == DocumentType.VEHICLE_RC) {
            saveVehicleRcVerificationRecord(saved, result);
        }

        if (saved.getDocumentType() == DocumentType.DRIVING_LICENSE) {
            saveDrivingLicenseVerificationRecord(saved, result);
        }

        applicationStatusService.refreshStatus(saved.getVerificationApplication().getId());

        log.info(
                "Document verification completed. documentId={}, status={}",
                saved.getDocumentId(),
                saved.getStatus()
        );

        return toResponse(saved);
    }

        @Override
        @Transactional
        public VerificationDocumentResponse resolveManualReview(
                        String documentId,
                        DocumentStatus decision,
                        String reason) {

                VerificationDocument document = documentRepository.findById(documentId)
                                .orElseThrow(() -> new VerificationDocumentNotFoundException(
                                                "Verification document not found."
                                ));

                if (document.getStatus() != DocumentStatus.MANUAL_REVIEW) {
                        throw new IllegalStateException("Only documents in MANUAL_REVIEW can receive a reviewer decision.");
                }

                if (decision != DocumentStatus.VERIFIED
                                && decision != DocumentStatus.REUPLOAD_REQUIRED
                                && decision != DocumentStatus.REJECTED) {
                        throw new IllegalArgumentException(
                                        "Reviewer decision must be VERIFIED, REUPLOAD_REQUIRED, or REJECTED."
                        );
                }

                if (decision != DocumentStatus.VERIFIED && (reason == null || reason.isBlank())) {
                        throw new IllegalArgumentException("A reason is required for re-upload or rejection decisions.");
                }

                documentStatusTransitionService.transition(document, decision);
                document.setRejectionReason(decision == DocumentStatus.VERIFIED ? null : reason.trim());
                document.setVerifiedAt(decision == DocumentStatus.VERIFIED ? LocalDateTime.now() : null);

                VerificationDocument saved = documentRepository.save(document);
                panVerificationRecordRepository.findById(documentId).ifPresent(record -> {
                        record.setDecision(decision);
                        record.setDecisionReason(document.getRejectionReason());
                        record.setCheckedAt(LocalDateTime.now());
                        panVerificationRecordRepository.save(record);
                });
                gstVerificationRecordRepository.findById(documentId).ifPresent(record -> {
                        record.setDecision(decision);
                        record.setDecisionReason(document.getRejectionReason());
                        record.setCheckedAt(LocalDateTime.now());
                        gstVerificationRecordRepository.save(record);
                });
            fssaiVerificationRecordRepository.findById(documentId).ifPresent(record -> {
                record.setDecision(decision);
                record.setDecisionReason(document.getRejectionReason());
                record.setCheckedAt(LocalDateTime.now());
                fssaiVerificationRecordRepository.save(record);
            });
            vehicleInsuranceVerificationRecordRepository.findById(documentId)
                    .ifPresent(record -> {
                        record.setDecision(decision);
                        record.setDecisionReason(document.getRejectionReason());
                        record.setCheckedAt(LocalDateTime.now());
                        vehicleInsuranceVerificationRecordRepository.save(record);
                    });
            vehicleRcVerificationRecordRepository.findById(documentId)
                    .ifPresent(record -> {
                        record.setDecision(decision);
                        record.setDecisionReason(document.getRejectionReason());
                        record.setCheckedAt(LocalDateTime.now());
                        vehicleRcVerificationRecordRepository.save(record);
                    });
            drivingLicenseVerificationRecordRepository.findById(documentId)
                    .ifPresent(record -> {
                        record.setDecision(decision);
                        record.setDecisionReason(document.getRejectionReason());
                        record.setCheckedAt(LocalDateTime.now());
                        drivingLicenseVerificationRecordRepository.save(record);
                    });
                applicationStatusService.refreshStatus(saved.getVerificationApplication().getId());

                return toResponse(saved);
        }

        private boolean isProcessable(DocumentStatus status) {
                return status == DocumentStatus.UPLOADED
                                || status == DocumentStatus.UNDER_REVIEW
                                || status == DocumentStatus.REUPLOAD_REQUIRED
                                || status == DocumentStatus.INVALID
                                || status == DocumentStatus.EXPIRED;
        }

        private void savePanVerificationRecord(VerificationDocument document, VerificationResult result) {
                Map<String, Object> extractedData = result.extractedData() == null
                                ? Map.of()
                                : result.extractedData();
                PanVerificationRecord record = panVerificationRecordRepository
                                .findById(document.getDocumentId())
                                .orElseGet(() -> PanVerificationRecord.builder()
                                                .verificationDocument(document)
                                                .build());

                record.setVerificationDocument(document);
                record.setExtractedPanNumber(value(extractedData, "panNumber"));
                record.setExtractedName(value(extractedData, "name"));
                record.setExtractedFatherName(value(extractedData, "fatherName"));
                record.setExtractedDateOfBirth(value(extractedData, "dateOfBirth"));
                record.setRegistryMatched(result.status() == DocumentStatus.VERIFIED);
                record.setDecision(result.status());
                record.setDecisionReason(result.reason());
                record.setCheckedAt(LocalDateTime.now());
                panVerificationRecordRepository.save(record);
        }

        private void saveGstVerificationRecord(VerificationDocument document, VerificationResult result) {
                Map<String, Object> extractedData = result.extractedData() == null
                                ? Map.of()
                                : result.extractedData();
                GstVerificationRecord record = gstVerificationRecordRepository
                                .findById(document.getDocumentId())
                                .orElseGet(() -> GstVerificationRecord.builder()
                                                .verificationDocument(document)
                                                .build());

                record.setVerificationDocument(document);
                record.setExtractedGstNumber(value(extractedData, "gstNumber"));
                record.setExtractedLegalName(value(extractedData, "legalName"));
                record.setExtractedTradeName(value(extractedData, "tradeName"));
                record.setExtractedBusinessAddress(value(extractedData, "businessAddress"));
                record.setRegistryMatched(result.status() == DocumentStatus.VERIFIED);
                record.setDecision(result.status());
                record.setDecisionReason(result.reason());
                record.setCheckedAt(LocalDateTime.now());
                gstVerificationRecordRepository.save(record);
        }

    private void saveFssaiVerificationRecord(
            VerificationDocument document,
            VerificationResult result
    ) {
        Map<String, Object> data = result.extractedData() == null
                ? Map.of()
                : result.extractedData();

        FssaiVerificationRecord record = fssaiVerificationRecordRepository
                .findById(document.getDocumentId())
                .orElseGet(() -> FssaiVerificationRecord.builder()
                        .verificationDocument(document)
                        .build());

        record.setVerificationDocument(document);

        record.setExtractedLicenseNumber(value(data, "licenseNumber"));
        record.setExtractedBusinessName(value(data, "businessName"));
        record.setExtractedPremisesAddress(value(data, "premisesAddress"));
        record.setExtractedKindOfBusiness(value(data, "kindOfBusiness"));
        record.setExtractedLicenseCategory(value(data, "licenseCategory"));

        record.setExtractedIssuedDate(
                parseDate(value(data, "issuedDate"))
        );

        record.setExtractedValidUntil(
                parseDate(value(data, "validUntil"))
        );

        record.setRegistryMatched(result.status() == DocumentStatus.VERIFIED);
        record.setDecision(result.status());
        record.setDecisionReason(result.reason());
        record.setCheckedAt(LocalDateTime.now());

        fssaiVerificationRecordRepository.save(record);
    }

    private void saveVehicleRcVerificationRecord(
            VerificationDocument document,
            VerificationResult result
    ) {
        Map<String, Object> data = result.extractedData() == null
                ? Map.of()
                : result.extractedData();

        VehicleRcVerificationRecord record =
                vehicleRcVerificationRecordRepository
                        .findById(document.getDocumentId())
                        .orElseGet(() -> VehicleRcVerificationRecord.builder()
                                .verificationDocument(document)
                                .build());

        record.setVerificationDocument(document);

        record.setExtractedRegistrationNumber(
                value(data, "registrationNumber")
        );
        record.setExtractedOwnerName(value(data, "ownerName"));
        record.setExtractedVehicleClass(value(data, "vehicleClass"));
        record.setExtractedFuelType(value(data, "fuelType"));
        record.setExtractedManufacturer(value(data, "manufacturer"));
        record.setExtractedModel(value(data, "model"));
        record.setExtractedChassisNumber(value(data, "chassisNumber"));
        record.setExtractedEngineNumber(value(data, "engineNumber"));

        record.setRegistryMatched(result.status() == DocumentStatus.VERIFIED);
        record.setDecision(result.status());
        record.setDecisionReason(result.reason());
        record.setCheckedAt(LocalDateTime.now());

        vehicleRcVerificationRecordRepository.save(record);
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


    private LocalDate parseDate(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        List<DateTimeFormatter> formatters = List.of(
                DateTimeFormatter.ISO_LOCAL_DATE,
                DateTimeFormatter.ofPattern("d/M/uuuu")
                        .withResolverStyle(ResolverStyle.STRICT),
                DateTimeFormatter.ofPattern("d-M-uuuu")
                        .withResolverStyle(ResolverStyle.STRICT),
                DateTimeFormatter.ofPattern("d-MMM-uuuu", java.util.Locale.ENGLISH)
                        .withResolverStyle(ResolverStyle.STRICT),
                DateTimeFormatter.ofPattern("d MMM uuuu", java.util.Locale.ENGLISH)
                        .withResolverStyle(ResolverStyle.STRICT),
                DateTimeFormatter.ofPattern("d MMMM uuuu", java.util.Locale.ENGLISH)
                        .withResolverStyle(ResolverStyle.STRICT)
        );

        for (DateTimeFormatter formatter : formatters) {
            try {
                return LocalDate.parse(value.trim(), formatter);
            } catch (DateTimeParseException ignored) {
                // Try the next supported date format.
            }
        }

        return null;
    }
    private VerificationDocumentResponse toResponse(VerificationDocument document) {

        if (document.getDocumentType() == DocumentType.FSSAI) {
            return fssaiVerificationRecordRepository
                    .findById(document.getDocumentId())
                    .map(record -> mapper.toVerificationDocumentResponse(
                            document,
                            toFssaiExtractedData(record)
                    ))
                    .orElseGet(() -> mapper.toVerificationDocumentResponse(document));
        }

        if (document.getDocumentType() == DocumentType.GST) {
            return gstVerificationRecordRepository.findById(document.getDocumentId())
                    .map(record -> mapper.toVerificationDocumentResponse(
                            document,
                            toGstExtractedData(record)
                    ))
                    .orElseGet(() -> mapper.toVerificationDocumentResponse(document));
        }

        if (document.getDocumentType() == DocumentType.PAN) {
            return panVerificationRecordRepository.findById(document.getDocumentId())
                    .map(record -> mapper.toVerificationDocumentResponse(
                            document,
                            toExtractedData(record)
                    ))
                    .orElseGet(() -> mapper.toVerificationDocumentResponse(document));
        }

        if (document.getDocumentType() == DocumentType.VEHICLE_INSURANCE) {
            return vehicleInsuranceVerificationRecordRepository
                    .findById(document.getDocumentId())
                    .map(record -> mapper.toVerificationDocumentResponse(
                            document,
                            toVehicleInsuranceExtractedData(record)
                    ))
                    .orElseGet(() -> mapper.toVerificationDocumentResponse(document));
        }

        if (document.getDocumentType() == DocumentType.VEHICLE_RC) {
            return vehicleRcVerificationRecordRepository
                    .findById(document.getDocumentId())
                    .map(record -> mapper.toVerificationDocumentResponse(
                            document,
                            toVehicleRcExtractedData(record)
                    ))
                    .orElseGet(() -> mapper.toVerificationDocumentResponse(document));
        }

        if (document.getDocumentType() == DocumentType.DRIVING_LICENSE) {
            return drivingLicenseVerificationRecordRepository
                    .findById(document.getDocumentId())
                    .map(record -> mapper.toVerificationDocumentResponse(
                            document,
                            toDrivingLicenseExtractedData(record)
                    ))
                    .orElseGet(() -> mapper.toVerificationDocumentResponse(document));
        }

        return mapper.toVerificationDocumentResponse(document);
    }

    private void saveDrivingLicenseVerificationRecord(
            VerificationDocument document,
            VerificationResult result
    ) {
        Map<String, Object> data = result.extractedData() == null
                ? Map.of()
                : result.extractedData();

        DrivingLicenseVerificationRecord record =
                drivingLicenseVerificationRecordRepository
                        .findById(document.getDocumentId())
                        .orElseGet(() -> DrivingLicenseVerificationRecord.builder()
                                .verificationDocument(document)
                                .build());

        record.setVerificationDocument(document);

        record.setExtractedDlNumber(value(data, "dlNumber"));
        record.setExtractedName(value(data, "name"));
        record.setExtractedDateOfBirth(parseDate(value(data, "dateOfBirth")));
        record.setExtractedAddress(value(data, "address"));
        record.setExtractedAuthorisationToDrive(value(data, "authorisationToDrive"));
        record.setExtractedValidFrom(parseDate(value(data, "validFrom")));
        record.setExtractedValidTo(parseDate(value(data, "validTo")));

        record.setRegistryMatched(result.status() == DocumentStatus.VERIFIED);
        record.setDecision(result.status());
        record.setDecisionReason(result.reason());
        record.setCheckedAt(LocalDateTime.now());

        drivingLicenseVerificationRecordRepository.save(record);
    }

    private Map<String, Object> toDrivingLicenseExtractedData(
            DrivingLicenseVerificationRecord record
    ) {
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

    private void saveVehicleInsuranceVerificationRecord(
            VerificationDocument document,
            VerificationResult result
    ) {
        Map<String, Object> data = result.extractedData() == null
                ? Map.of()
                : result.extractedData();

        VehicleInsuranceVerificationRecord record =
                vehicleInsuranceVerificationRecordRepository
                        .findById(document.getDocumentId())
                        .orElseGet(() -> VehicleInsuranceVerificationRecord.builder()
                                .verificationDocument(document)
                                .build());

        record.setVerificationDocument(document);

        record.setExtractedPolicyNumber(value(data, "policyNumber"));
        record.setExtractedRegistrationNumber(value(data, "registrationNumber"));
        record.setExtractedOwnerName(value(data, "ownerName"));
        record.setExtractedInsuranceCompany(value(data, "insuranceCompany"));
        record.setExtractedInsuranceValidUntil(
                parseDate(value(data, "insuranceValidUntil"))
        );
        record.setExtractedVehicleModel(value(data, "vehicleModel"));
        record.setExtractedFuelType(value(data, "fuelType"));
        record.setExtractedChassisNumber(value(data, "chassisNumber"));
        record.setExtractedEngineNumber(value(data, "engineNumber"));

        record.setRegistryMatched(result.status() == DocumentStatus.VERIFIED);
        record.setDecision(result.status());
        record.setDecisionReason(result.reason());
        record.setCheckedAt(LocalDateTime.now());

        vehicleInsuranceVerificationRecordRepository.save(record);
    }

        private Map<String, Object> toExtractedData(PanVerificationRecord record) {
                Map<String, Object> data = new HashMap<>();
                putIfPresent(data, "panNumber", record.getExtractedPanNumber());
                putIfPresent(data, "name", record.getExtractedName());
                putIfPresent(data, "fatherName", record.getExtractedFatherName());
                putIfPresent(data, "dateOfBirth", record.getExtractedDateOfBirth());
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

        private void putIfPresent(Map<String, Object> values, String key, Object value) {
                if (value != null) {
                        values.put(key, value);
                }
        }

        private String value(Map<String, Object> data, String key) {
                Object value = data.get(key);
                return value == null || value.toString().isBlank() ? null : value.toString().trim();
        }

}