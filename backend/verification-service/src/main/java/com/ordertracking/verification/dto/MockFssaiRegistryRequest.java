package com.ordertracking.verification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class MockFssaiRegistryRequest {

    @NotBlank
    @Pattern(
            regexp = "[0-9]{14}",
            message = "FSSAI license number must contain exactly 14 digits"
    )
    private String licenseNumber;

    @NotBlank
    @Size(max = 200)
    private String businessName;

    @Size(max = 1000)
    private String premisesAddress;

    @Size(max = 1000)
    private String kindOfBusiness;

    @Size(max = 100)
    private String licenseCategory;

    @NotNull
    private LocalDate issuedDate;

    @NotNull
    private LocalDate validUntil;

    private boolean active = true;
}