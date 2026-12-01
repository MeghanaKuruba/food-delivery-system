package com.ordertracking.verification.dto;

public record MockGstRegistryResponse(
        String gstNumber,
        String legalName,
        String tradeName,
        String businessAddress,
        String source
) {
}
