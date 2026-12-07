package com.ordertracking.verification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class MockVehicleInsuranceRegistryRequest {

    @NotBlank
    @Size(max = 100)
    private String policyNumber;

    @NotBlank
    @Size(max = 20)
    private String registrationNumber;

    @NotBlank
    @Size(max = 200)
    private String ownerName;

    @NotBlank
    @Size(max = 200)
    private String insuranceCompany;

    @NotNull
    private LocalDate insuranceValidUntil;

    @Size(max = 200)
    private String vehicleModel;

    @Size(max = 50)
    private String fuelType;

    @Size(max = 100)
    private String chassisNumber;

    @Size(max = 100)
    private String engineNumber;

    private boolean active = true;
}