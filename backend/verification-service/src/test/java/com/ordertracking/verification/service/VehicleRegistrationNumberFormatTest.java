package com.ordertracking.verification.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VehicleRegistrationNumberFormatTest {

    @ParameterizedTest
    @ValueSource(strings = {"MH12AB1234", "mh-12-ab-1234", "DL 3C AB 1234", "KA011234", "22BH1234AA"})
    void acceptsValidRegistrationNumbers(String value) {
        assertTrue(VehicleRegistrationNumberFormat.isValid(value));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "INVALID", "MH12AB12", "1234MH12", "MH12ABCD1234"})
    void rejectsMalformedRegistrationNumbers(String value) {
        assertFalse(VehicleRegistrationNumberFormat.isValid(value));
    }
}
