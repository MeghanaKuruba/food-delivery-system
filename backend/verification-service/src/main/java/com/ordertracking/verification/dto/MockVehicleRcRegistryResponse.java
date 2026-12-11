package com.ordertracking.verification.dto;

public record MockVehicleRcRegistryResponse(
        String registrationNumber,
        String ownerName,
        String vehicleClass,
        String fuelType,
        String manufacturer,
        String model,
        String chassisNumber,
        String engineNumber,
        boolean active,
        String source
) {
}