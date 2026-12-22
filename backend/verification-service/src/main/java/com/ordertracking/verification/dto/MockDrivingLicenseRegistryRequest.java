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
public class MockDrivingLicenseRegistryRequest {

    @NotBlank
    @Pattern(
            regexp = "[A-Za-z]{2}[\\s-]?[0-9]{2}[\\s-]?[0-9]{4}[\\s-]?[0-9]{7}",
            message = "Invalid driving licence number format. Expected e.g. MH12 20110012345"
    )
    private String dlNumber;

    @NotBlank
    @Size(max = 200)
    private String name;

    @NotNull
    private LocalDate dateOfBirth;

    @Size(max = 500)
    private String address;

    @Size(max = 200)
    private String authorisationToDrive;

    private LocalDate validFrom;

    @NotNull
    private LocalDate validTo;

    private boolean active = true;
}
