package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.dto.VerificationResult;
import com.ordertracking.verification.entity.MockVehicleRcRegistryRecord;
import com.ordertracking.verification.enums.DocumentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class VehicleRcVerificationDecisionService {

    private final MockVehicleRcRegistryService registryService;

    public VerificationResult decide(OcrResult ocrResult) {

        Map<String, Object> data = ocrResult.extractedData() == null
                ? Map.of()
                : ocrResult.extractedData();

        String registrationNumber =
                normalizeIdentifier(value(data, "registrationNumber"));

        String ownerName =
                normalizeText(value(data, "ownerName"));

        String chassisNumber =
                normalizeIdentifier(value(data, "chassisNumber"));

        String engineNumber =
                normalizeIdentifier(value(data, "engineNumber"));

        if (!registrationNumber.isBlank()
                && !VehicleRegistrationNumberFormat.isValid(registrationNumber)) {

            return result(
                    DocumentStatus.REUPLOAD_REQUIRED,
                    "Vehicle registration number does not match the expected format. Please upload a clearer RC document.",
                    data
            );
        }

        if (registrationNumber.isBlank()
                || ownerName.isBlank()
                || chassisNumber.isBlank()
                || engineNumber.isBlank()) {

            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "One or more essential RC details could not be extracted. Manual review is required.",
                    data
            );
        }

        MockVehicleRcRegistryRecord registry =
                registryService.findByRegistrationNumber(registrationNumber)
                        .orElse(null);

        if (registry == null) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "No matching vehicle was found in the mock RC registry. Manual review is required.",
                    data
            );
        }

        if (!registry.isActive()) {
            return result(
                    DocumentStatus.REJECTED,
                    "The mock RC registry record is inactive.",
                    data
            );
        }

        boolean matches =
                registrationNumber.equals(
                        normalizeIdentifier(registry.getRegistrationNumber())
                )
                        && ownerName.equals(normalizeText(registry.getOwnerName()))
                        && chassisNumber.equals(
                        normalizeIdentifier(registry.getChassisNumber())
                )
                        && engineNumber.equals(
                        normalizeIdentifier(registry.getEngineNumber())
                )
                        && optionalFieldMatches(
                        value(data, "vehicleClass"), registry.getVehicleClass()
                )
                        && optionalFieldMatches(
                        value(data, "fuelType"), registry.getFuelType()
                )
                        && optionalFieldMatches(
                        value(data, "manufacturer"), registry.getManufacturer()
                )
                        && optionalFieldMatches(
                        value(data, "model"), registry.getModel()
                );

        if (!matches) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "Extracted vehicle RC details do not match the mock registry record. Manual review is required.",
                    data
            );
        }

        return result(
                DocumentStatus.VERIFIED,
                "Extracted vehicle RC details match the active mock registry record.",
                data
        );
    }

    private VerificationResult result(
            DocumentStatus status,
            String reason,
            Map<String, Object> data
    ) {
        return new VerificationResult(status, reason, data);
    }

    private String value(Map<String, Object> data, String field) {
        Object value = data.get(field);
        return value == null ? "" : value.toString().trim();
    }

    private String normalizeIdentifier(String value) {
        return value.replaceAll("[^a-zA-Z0-9]", "")
                .toUpperCase(Locale.ROOT);
    }

    private String normalizeText(String value) {
        return value.trim()
                .replaceAll("\\s+", " ")
                .toUpperCase(Locale.ROOT);
    }

    private boolean optionalFieldMatches(String extracted, String registry) {
        if (extracted == null || extracted.isBlank()) {
            return true;
        }

        if (registry == null || registry.isBlank()) {
            return false;
        }

        return normalizeText(extracted).equals(normalizeText(registry));
    }
}