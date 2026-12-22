package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.dto.VerificationResult;
import com.ordertracking.verification.entity.MockDrivingLicenseRegistryRecord;
import com.ordertracking.verification.enums.DocumentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DrivingLicenseVerificationDecisionService {

    /*
     * Indian DL number: 2-letter state code + 2-digit RTO code
     * + 4-digit year of issue + 7-digit serial (15 characters
     * once spaces and dashes are removed), e.g. MH1220110012345.
     */
    private static final Pattern DL_NUMBER_PATTERN =
            Pattern.compile("^[A-Z]{2}[0-9]{13}$");

    private final MockDrivingLicenseRegistryService registryService;

    public VerificationResult decide(OcrResult ocrResult) {

        Map<String, Object> data = ocrResult.extractedData() == null
                ? Map.of()
                : ocrResult.extractedData();

        String dlNumber = normalizeIdentifier(value(data, "dlNumber"));

        if (dlNumber.isBlank()) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "Driving licence number could not be extracted. Manual review is required.",
                    data
            );
        }

        if (!DL_NUMBER_PATTERN.matcher(dlNumber).matches()) {
            return result(
                    DocumentStatus.REUPLOAD_REQUIRED,
                    "Driving licence number does not match the expected format. Please upload a clearer driving licence.",
                    data
            );
        }

        String name = normalizeText(value(data, "name"));
        LocalDate dateOfBirth = parseDate(value(data, "dateOfBirth"));
        LocalDate validTo = parseDate(value(data, "validTo"));

        if (name.isBlank() || dateOfBirth == null || validTo == null) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "One or more essential driving licence details could not be extracted. Manual review is required.",
                    data
            );
        }

        if (validTo.isBefore(LocalDate.now())) {
            return result(
                    DocumentStatus.EXPIRED,
                    "The extracted driving licence has expired.",
                    data
            );
        }

        MockDrivingLicenseRegistryRecord registry =
                registryService.findByDlNumber(dlNumber).orElse(null);

        if (registry == null) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "No matching licence was found in the mock driving licence registry. Manual review is required.",
                    data
            );
        }

        if (!registry.isActive()) {
            return result(
                    DocumentStatus.REJECTED,
                    "The mock driving licence registry record is inactive.",
                    data
            );
        }

        /*
         * Address is not compared: OCR reads multi-line addresses
         * unreliably, and real DL verification APIs match identity
         * (number, name, DOB) and validity rather than address.
         */
        boolean matches =
                dlNumber.equals(normalizeIdentifier(registry.getDlNumber()))
                        && name.equals(normalizeText(registry.getName()))
                        && dateOfBirth.equals(registry.getDateOfBirth())
                        && validTo.equals(registry.getValidTo())
                        && optionalDateMatches(
                        parseDate(value(data, "validFrom")), registry.getValidFrom()
                )
                        && optionalVehicleClassesMatch(
                        value(data, "authorisationToDrive"), registry.getAuthorisationToDrive()
                );

        if (!matches) {
            return result(
                    DocumentStatus.MANUAL_REVIEW,
                    "Extracted driving licence details do not match the mock registry record. Manual review is required.",
                    data
            );
        }

        if (registry.getValidTo().isBefore(LocalDate.now())) {
            return result(
                    DocumentStatus.EXPIRED,
                    "The driving licence has expired according to the mock registry.",
                    data
            );
        }

        return result(
                DocumentStatus.VERIFIED,
                "Extracted driving licence details match the active mock registry record.",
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

    private boolean optionalDateMatches(LocalDate extracted, LocalDate registry) {
        if (extracted == null) {
            return true;
        }
        return extracted.equals(registry);
    }

    /*
     * Vehicle classes (e.g. "MCWG, LMV") are compared as a set so
     * that order and separators do not matter.
     */
    private boolean optionalVehicleClassesMatch(String extracted, String registry) {
        if (extracted == null || extracted.isBlank()) {
            return true;
        }

        if (registry == null || registry.isBlank()) {
            return false;
        }

        return vehicleClasses(extracted).equals(vehicleClasses(registry));
    }

    private Set<String> vehicleClasses(String value) {
        return Arrays.stream(value.toUpperCase(Locale.ROOT).split("[^A-Z0-9-]+"))
                .filter(token -> !token.isBlank())
                .collect(Collectors.toSet());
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
