package com.ordertracking.verification.controller;

import com.ordertracking.verification.dto.MockVehicleInsuranceRegistryRequest;
import com.ordertracking.verification.dto.MockVehicleInsuranceRegistryResponse;
import com.ordertracking.verification.service.MockVehicleInsuranceRegistryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/verifications/mock-registry/vehicle-insurance")
@RequiredArgsConstructor
public class MockVehicleInsuranceRegistryController {

    private final MockVehicleInsuranceRegistryService registryService;

    @PostMapping
    public ResponseEntity<MockVehicleInsuranceRegistryResponse> addRecord(
            @Valid @RequestBody MockVehicleInsuranceRegistryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registryService.addRecord(request));
    }
}