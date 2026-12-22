package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.dto.VerificationResult;
import com.ordertracking.verification.entity.MockVehicleInsuranceRegistryRecord;
import com.ordertracking.verification.enums.DocumentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class VehicleInsuranceVerificationDecisionService {

    private final MockVehicleInsuranceRegistryService registryService;

    public VerificationResult decide(OcrResult ocrResult) {

        Map<String, Object> data = ocrResult.extractedData() == null
                ? Map.of()
                : ocrResult.extractedData();

        String policyNumber = normalizeIdentifier(value(data, "policyNumber"));
        String registrationNumber = VehicleRegistrationNumberFormat.normalize(value(data, "registrationNumber"));
        String ownerName = normalizeText(value(data, "ownerName"));
        String insuranceCompany = normalizeText(value(data, "insuranceCompany"));

        String validUntilText = value(data, "insuranceValidUntil");
        LocalDate extractedValidUntil = parseDate(validUntilText);

        /*
         * Policy numbers are insurer-specific, so only the vehicle
         * registration number has a standard format to validate.
         */
        if (!registrationNumber.isBlank()
                && !VehicleRegistrationNumberFormat.isValid(registrationNumber)) {

            return result(
                    DocumentStatus.REUPLOAD_REQUIRED,
                    "Vehicle registration number on the insurance document does not match the expected format. Please upload a clearer insurance document.",
                    data
            );
        }

        if (policyNumber.isBlank()
                || registrationNumber.isBlank()
                || ownerName.isBlank()
                || insuranceCompany.isBlank()
                || extractedValidUntil == null) {

            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "One or more essential insurance details could not be extracted. Manual review is required.",
                    data
            );
        }

        if (extractedValidUntil.isBefore(LocalDate.now())) {
            return result(
                    DocumentStatus.EXPIRED,
                    "The extracted vehicle insurance policy has expired.",
                    data
            );
        }

        MockVehicleInsuranceRegistryRecord registry =
                registryService.findByPolicyNumber(policyNumber).orElse(null);

        if (registry == null) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "No matching policy was found in the mock vehicle insurance registry. Manual review is required.",
                    data
            );
        }

        if (!registry.isActive()) {
            return result(
                    DocumentStatus.REJECTED,
                    "The mock vehicle insurance registry record is inactive.",
                    data
            );
        }

        boolean matches =
                policyNumber.equals(normalizeIdentifier(registry.getPolicyNumber()))
                        && registrationNumber.equals(VehicleRegistrationNumberFormat.normalize(registry.getRegistrationNumber()))
                        && ownerName.equals(normalizeText(registry.getOwnerName()))
                        && insuranceCompany.equals(normalizeText(registry.getInsuranceCompany()))
                        && extractedValidUntil.equals(registry.getInsuranceValidUntil())
                        && optionalFieldMatches(value(data, "vehicleModel"), registry.getVehicleModel())
                        && optionalFieldMatches(value(data, "fuelType"), registry.getFuelType())
                        && optionalFieldMatches(value(data, "chassisNumber"), registry.getChassisNumber())
                        && optionalFieldMatches(value(data, "engineNumber"), registry.getEngineNumber());

        if (!matches) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "Extracted vehicle insurance details do not match the mock registry record. Manual review is required.",
                    data
            );
        }

        if (registry.getInsuranceValidUntil().isBefore(LocalDate.now())) {
            return result(
                    DocumentStatus.EXPIRED,
                    "The insurance policy has expired according to the mock registry.",
                    data
            );
        }

        return result(
                DocumentStatus.VERIFIED,
                "Extracted vehicle insurance details match the active mock registry record.",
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
        return value.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    private String normalizeText(String value) {
        return value.trim()
                .replaceAll("\\s+", " ")
                .toUpperCase(Locale.ROOT);
    }

    /*
     * Optional fields are compared when OCR extracted them.
     * If OCR did not extract an optional field, it does not
     * block a match on the essential policy details.
     */
    private boolean optionalFieldMatches(String extracted, String registry) {
        if (extracted == null || extracted.isBlank()) {
            return true;
        }

        if (registry == null || registry.isBlank()) {
            return false;
        }

        return normalizeText(extracted).equals(normalizeText(registry));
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
                DateTimeFormatter.ofPattern("d-MMM-uuuu", Locale.ENGLISH)
                        .withResolverStyle(ResolverStyle.STRICT),
                DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH)
                        .withResolverStyle(ResolverStyle.STRICT),
                DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.ENGLISH)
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
}