package com.ordertracking.verification.dto;

import java.time.LocalDate;

public record MockVehicleInsuranceRegistryResponse(
        String policyNumber,
        String registrationNumber,
        String ownerName,
        String insuranceCompany,
        LocalDate insuranceValidUntil,
        String vehicleModel,
        String fuelType,
        String chassisNumber,
        String engineNumber,
        boolean active,
        String source
) {
}