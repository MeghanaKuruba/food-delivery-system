package com.ordertracking.verification.dto;

import java.time.LocalDate;

public record MockFssaiRegistryResponse(
        String licenseNumber,
        String businessName,
        String premisesAddress,
        String kindOfBusiness,
        String licenseCategory,
        LocalDate issuedDate,
        LocalDate validUntil,
        boolean active,
        String source
) {
}