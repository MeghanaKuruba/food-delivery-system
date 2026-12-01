package com.ordertracking.verification.dto;

import lombok.Builder;

import java.time.LocalDate;

@Builder
public record MockPanRegistryResponse(
        String panNumber,
        String fullName,
        String fatherName,
        LocalDate dateOfBirth,
        String source
) {
}