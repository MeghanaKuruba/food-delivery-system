package com.ordertracking.verification.service;

import java.util.Locale;
import java.util.regex.Pattern;

/*
 * Indian vehicle registration number formats (spaces and dashes removed):
 * - Standard: state code + RTO code + optional series + 4-digit number, e.g. MH12AB1234, DL3CAB1234
 * - Bharat (BH) series: year + BH + 4-digit number + series, e.g. 22BH1234AA
 */
public final class VehicleRegistrationNumberFormat {

    private static final Pattern STANDARD =
            Pattern.compile("^[A-Z]{2}[0-9]{1,2}[A-Z]{0,3}[0-9]{4}$");

    private static final Pattern BHARAT_SERIES =
            Pattern.compile("^[0-9]{2}BH[0-9]{4}[A-Z]{1,2}$");

    private VehicleRegistrationNumberFormat() {
    }

    public static String normalize(String value) {
        return value == null
                ? ""
                : value.replaceAll("[^a-zA-Z0-9]", "").toUpperCase(Locale.ROOT);
    }

    public static boolean isValid(String value) {
        String normalized = normalize(value);
        return STANDARD.matcher(normalized).matches()
                || BHARAT_SERIES.matcher(normalized).matches();
    }
}
