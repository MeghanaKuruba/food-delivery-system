package com.ordertracking.verification.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MockPanRegistryRequest {

    @NotBlank
    @Pattern(regexp = "[A-Za-z]{5}[0-9]{4}[A-Za-z]", message = "Invalid PAN format")
    private String panNumber;

    @NotBlank
    @JsonAlias("name")
    private String fullName;

    @NotBlank
    private String fatherName;

    @NotBlank
    @Pattern(
            regexp = "(?:[0-9]{2}/[0-9]{2}/[0-9]{4}|[0-9]{4}-[0-9]{2}-[0-9]{2})",
            message = "Date of birth must use dd/MM/yyyy or yyyy-MM-dd"
    )
    private String dateOfBirth;
}