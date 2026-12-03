package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.dto.VerificationResult;
import com.ordertracking.verification.entity.MockFssaiRegistryRecord;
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
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class FssaiVerificationDecisionService {

    private static final Pattern LICENSE_PATTERN =
            Pattern.compile("^[0-9]{14}$");

    private final MockFssaiRegistryService mockFssaiRegistryService;

    public VerificationResult decide(OcrResult ocrResult) {

        Map<String, Object> data = ocrResult.extractedData() == null
                ? Map.of()
                : ocrResult.extractedData();

        String licenseNumber = value(data, "licenseNumber")
                .replaceAll("\\s+", "");

        if (!LICENSE_PATTERN.matcher(licenseNumber).matches()) {
            return result(
                    DocumentStatus.REUPLOAD_REQUIRED,
                    "FSSAI license number is missing or invalid. Please upload a clearer document.",
                    data
            );
        }

        String businessName = value(data, "businessName");

        if (businessName.isBlank()) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "FSSAI license number was extracted, but business name is missing.",
                    data
            );
        }

        LocalDate extractedValidUntil = parseDate(value(data, "validUntil"));

        if (extractedValidUntil == null) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "FSSAI license validity date is missing or unreadable.",
                    data
            );
        }

        if (extractedValidUntil.isBefore(LocalDate.now())) {
            return result(
                    DocumentStatus.EXPIRED,
                    "The extracted FSSAI license has expired.",
                    data
            );
        }

        MockFssaiRegistryRecord registryRecord = mockFssaiRegistryService
                .findByLicenseNumber(licenseNumber)
                .orElse(null);

        if (registryRecord == null) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "No matching record was found in the mock FSSAI registry. Manual review is required.",
                    data
            );
        }

        if (!registryRecord.isActive()) {
            return result(
                    DocumentStatus.REJECTED,
                    "The mock FSSAI registry record is inactive.",
                    data
            );
        }

        if (!normalize(businessName).equals(normalize(registryRecord.getBusinessName()))) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "Extracted FSSAI business name does not match the mock registry record.",
                    data
            );
        }

        if (!extractedValidUntil.equals(registryRecord.getValidUntil())) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "Extracted FSSAI validity date does not match the mock registry record.",
                    data
            );
        }

        if (registryRecord.getValidUntil().isBefore(LocalDate.now())) {
            return result(
                    DocumentStatus.EXPIRED,
                    "The FSSAI license has expired according to the mock registry.",
                    data
            );
        }

        return result(
                DocumentStatus.VERIFIED,
                "FSSAI license number, business name and validity match the active mock registry record.",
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

    private String normalize(String value) {
        return value.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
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
                // Try next format.
            }
        }

        return null;
    }
}