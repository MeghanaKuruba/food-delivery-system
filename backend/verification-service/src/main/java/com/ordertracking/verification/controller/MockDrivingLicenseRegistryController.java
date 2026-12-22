package com.ordertracking.verification.controller;

import com.ordertracking.verification.dto.MockDrivingLicenseRegistryRequest;
import com.ordertracking.verification.dto.MockDrivingLicenseRegistryResponse;
import com.ordertracking.verification.service.MockDrivingLicenseRegistryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/verifications/mock-registry/driving-license")
@RequiredArgsConstructor
public class MockDrivingLicenseRegistryController {

    private final MockDrivingLicenseRegistryService registryService;

    @PostMapping
    public ResponseEntity<MockDrivingLicenseRegistryResponse> addRecord(
            @Valid @RequestBody MockDrivingLicenseRegistryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registryService.addRecord(request));
    }
}
