package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.PageResponse;
import com.ordertracking.verification.dto.ReviewDetailsResponse;
import com.ordertracking.verification.dto.ReviewDetailsResponse.FieldComparison;
import com.ordertracking.verification.dto.ReviewQueueItemResponse;
import com.ordertracking.verification.dto.VerificationDocumentResponse;
import com.ordertracking.verification.entity.VerificationApplication;
import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.exception.VerificationDocumentNotFoundException;
import com.ordertracking.verification.repository.VerificationDocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Backend for the reviewer console: the manual review queue and the
 * "extracted vs registry" comparison shown next to the document image.
 *
 * TODO(security): restrict to ADMIN via JWT once the API gateway / JWT validation exists.
 */
@Service
@RequiredArgsConstructor
public class ManualReviewService {

    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT),
            DateTimeFormatter.ofPattern("d-M-uuuu").withResolverStyle(ResolverStyle.STRICT),
            DateTimeFormatter.ofPattern("d-MMM-uuuu", Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT),
            DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT)
    );

    private final VerificationDocumentRepository documentRepository;

    private final VerificationDocumentService verificationDocumentService;

    private final MockPanRegistryService panRegistryService;

    private final MockGstRegistryService gstRegistryService;

    private final MockFssaiRegistryService fssaiRegistryService;

    private final MockVehicleRcRegistryService vehicleRcRegistryService;

    private final MockVehicleInsuranceRegistryService vehicleInsuranceRegistryService;

    private final MockDrivingLicenseRegistryService drivingLicenseRegistryService;

    @Value("${verification.review.stuck-after-minutes:5}")
    private long stuckAfterMinutes;

    @Transactional(readOnly = true)
    public PageResponse<ReviewQueueItemResponse> getReviewQueue(DocumentType documentType, int page, int size) {

        LocalDateTime now = LocalDateTime.now();

        Page<VerificationDocument> result = documentRepository.findReviewQueue(
                DocumentStatus.MANUAL_REVIEW,
                DocumentStatus.UNDER_REVIEW,
                now.minusMinutes(stuckAfterMinutes),
                documentType,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100))
        );

        List<ReviewQueueItemResponse> items = result.getContent()
                .stream()
                .map(document -> toQueueItem(document, now))
                .toList();

        return new PageResponse<>(
                items,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public ReviewDetailsResponse getReviewDetails(String documentId) {

        VerificationDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new VerificationDocumentNotFoundException(
                        "Verification document not found."
                ));

        VerificationDocumentResponse documentResponse = verificationDocumentService.getDocument(documentId);

        Map<String, Object> extracted = documentResponse.getExtractedData() == null
                ? Map.of()
                : documentResponse.getExtractedData();

        Map<String, Object> registry = findRegistryRecord(document.getDocumentType(), extracted);

        VerificationApplication application = document.getVerificationApplication();

        return new ReviewDetailsResponse(
                documentResponse,
                application.getId(),
                application.getReferenceId(),
                application.getApplicantType(),
                application.getAuthUserId(),
                "/verifications/documents/" + documentId + "/file",
                registry != null,
                registry,
                compare(extracted, registry)
        );
    }

    private ReviewQueueItemResponse toQueueItem(VerificationDocument document, LocalDateTime now) {

        VerificationApplication application = document.getVerificationApplication();

        LocalDateTime waitingSince = document.getStatusChangedAt() == null
                ? document.getUploadedAt()
                : document.getStatusChangedAt();

        boolean stuck = document.getStatus() == DocumentStatus.UNDER_REVIEW;

        return new ReviewQueueItemResponse(
                document.getDocumentId(),
                document.getDocumentType(),
                document.getStatus(),
                stuck
                        ? "Background verification has not finished. Retry verification."
                        : document.getRejectionReason(),
                stuck,
                application.getId(),
                application.getReferenceId(),
                application.getApplicantType(),
                application.getAuthUserId(),
                document.getUploadedAt(),
                waitingSince,
                waitingSince == null ? 0 : Duration.between(waitingSince, now).toMinutes()
        );
    }

    /*
     * The registry record is looked up by the document number that OCR extracted.
     * Keys use the same names as the extracted data so they can be compared.
     */
    private Map<String, Object> findRegistryRecord(DocumentType documentType, Map<String, Object> extracted) {

        return switch (documentType) {
            case PAN -> lookup(extracted, "panNumber", number -> panRegistryService.findByPanNumber(number)
                    .map(record -> fields(
                            "panNumber", record.getPanNumber(),
                            "name", record.getFullName(),
                            "fatherName", record.getFatherName(),
                            "dateOfBirth", record.getDateOfBirth()
                    )).orElse(null));
            case GST -> lookup(extracted, "gstNumber", number -> gstRegistryService.findByGstNumber(number)
                    .map(record -> fields(
                            "gstNumber", record.getGstNumber(),
                            "legalName", record.getLegalName(),
                            "tradeName", record.getTradeName(),
                            "businessAddress", record.getBusinessAddress()
                    )).orElse(null));
            case FSSAI -> lookup(extracted, "licenseNumber", number -> fssaiRegistryService.findByLicenseNumber(number)
                    .map(record -> fields(
                            "licenseNumber", record.getLicenseNumber(),
                            "businessName", record.getBusinessName(),
                            "premisesAddress", record.getPremisesAddress(),
                            "kindOfBusiness", record.getKindOfBusiness(),
                            "licenseCategory", record.getLicenseCategory(),
                            "issuedDate", record.getIssuedDate(),
                            "validUntil", record.getValidUntil(),
                            "active", record.isActive()
                    )).orElse(null));
            case VEHICLE_RC -> lookup(extracted, "registrationNumber", number -> vehicleRcRegistryService.findByRegistrationNumber(number)
                    .map(record -> fields(
                            "registrationNumber", record.getRegistrationNumber(),
                            "ownerName", record.getOwnerName(),
                            "vehicleClass", record.getVehicleClass(),
                            "fuelType", record.getFuelType(),
                            "manufacturer", record.getManufacturer(),
                            "model", record.getModel(),
                            "chassisNumber", record.getChassisNumber(),
                            "engineNumber", record.getEngineNumber(),
                            "active", record.isActive()
                    )).orElse(null));
            case VEHICLE_INSURANCE -> lookup(extracted, "policyNumber", number -> vehicleInsuranceRegistryService.findByPolicyNumber(number)
                    .map(record -> fields(
                            "policyNumber", record.getPolicyNumber(),
                            "registrationNumber", record.getRegistrationNumber(),
                            "ownerName", record.getOwnerName(),
                            "insuranceCompany", record.getInsuranceCompany(),
                            "insuranceValidUntil", record.getInsuranceValidUntil(),
                            "vehicleModel", record.getVehicleModel(),
                            "fuelType", record.getFuelType(),
                            "chassisNumber", record.getChassisNumber(),
                            "engineNumber", record.getEngineNumber(),
                            "active", record.isActive()
                    )).orElse(null));
            case DRIVING_LICENSE -> lookup(extracted, "dlNumber", number -> drivingLicenseRegistryService.findByDlNumber(number)
                    .map(record -> fields(
                            "dlNumber", record.getDlNumber(),
                            "name", record.getName(),
                            "dateOfBirth", record.getDateOfBirth(),
                            "address", record.getAddress(),
                            "authorisationToDrive", record.getAuthorisationToDrive(),
                            "validFrom", record.getValidFrom(),
                            "validTo", record.getValidTo(),
                            "active", record.isActive()
                    )).orElse(null));
            case OTHER -> null;
        };
    }

    private Map<String, Object> lookup(
            Map<String, Object> extracted,
            String numberField,
            Function<String, Map<String, Object>> finder
    ) {
        Object number = extracted.get(numberField);
        if (number == null || number.toString().isBlank()) {
            return null;
        }
        return finder.apply(number.toString());
    }

    private Map<String, Object> fields(Object... keyValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put((String) keyValues[i], keyValues[i + 1]);
        }
        return map;
    }

    List<FieldComparison> compare(Map<String, Object> extracted, Map<String, Object> registry) {

        Set<String> fieldNames = new LinkedHashSet<>();
        if (registry != null) {
            fieldNames.addAll(registry.keySet());
        }
        fieldNames.addAll(extracted.keySet());
        fieldNames.remove("active");

        List<FieldComparison> comparison = new ArrayList<>();
        for (String field : fieldNames) {
            Object extractedValue = extracted.get(field);
            Object registryValue = registry == null ? null : registry.get(field);
            comparison.add(new FieldComparison(field, extractedValue, registryValue, matches(extractedValue, registryValue)));
        }
        return comparison;
    }

    /*
     * Display aid only (the automated decision rules are in the decision services).
     * Dates are compared as dates; everything else ignoring case, spaces and punctuation.
     */
    private Boolean matches(Object extracted, Object registry) {

        if (isBlank(extracted) || isBlank(registry)) {
            return null;
        }

        LocalDate extractedDate = toDate(extracted);
        LocalDate registryDate = toDate(registry);
        if (extractedDate != null && registryDate != null) {
            return extractedDate.equals(registryDate);
        }

        return normalize(extracted).equals(normalize(registry));
    }

    private boolean isBlank(Object value) {
        return value == null || value.toString().isBlank();
    }

    private String normalize(Object value) {
        return value.toString().replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
    }

    private LocalDate toDate(Object value) {
        if (value instanceof LocalDate date) {
            return date;
        }
        for (DateTimeFormatter format : DATE_FORMATS) {
            try {
                return LocalDate.parse(value.toString().trim(), format);
            } catch (DateTimeParseException ignored) {
                // Not this format (or not a date at all).
            }
        }
        return null;
    }
}
