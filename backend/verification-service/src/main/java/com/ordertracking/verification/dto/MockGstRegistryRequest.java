package com.ordertracking.verification.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MockGstRegistryRequest {

    @NotBlank
    @Pattern(regexp = "[0-9]{2}[A-Za-z]{5}[0-9]{4}[A-Za-z][A-Za-z0-9]Z[A-Za-z0-9]", message = "Invalid GSTIN format")
    private String gstNumber;

    @NotBlank
    @Size(max = 200)
    @JsonAlias("legalName")
    private String legalName;

    @Size(max = 200)
    private String tradeName;

    @Size(max = 1000)
    private String businessAddress;
}
