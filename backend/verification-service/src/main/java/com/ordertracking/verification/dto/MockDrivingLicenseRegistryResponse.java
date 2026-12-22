package com.ordertracking.verification.dto;

import java.time.LocalDate;

public record MockDrivingLicenseRegistryResponse(
        String dlNumber,
        String name,
        LocalDate dateOfBirth,
        String address,
        String authorisationToDrive,
        LocalDate validFrom,
        LocalDate validTo,
        boolean active,
        String source
) {
}
