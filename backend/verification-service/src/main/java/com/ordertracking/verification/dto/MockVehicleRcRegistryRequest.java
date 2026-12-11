package com.ordertracking.verification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MockVehicleRcRegistryRequest {

    @NotBlank
    @Size(max = 20)
    private String registrationNumber;

    @NotBlank
    @Size(max = 200)
    private String ownerName;

    @Size(max = 100)
    private String vehicleClass;

    @Size(max = 50)
    private String fuelType;

    @Size(max = 200)
    private String manufacturer;

    @Size(max = 200)
    private String model;

    @NotBlank
    @Size(max = 100)
    private String chassisNumber;

    @NotBlank
    @Size(max = 100)
    private String engineNumber;

    private boolean active = true;
}
