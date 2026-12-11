package com.ordertracking.verification.controller;

import com.ordertracking.verification.dto.MockVehicleRcRegistryRequest;
import com.ordertracking.verification.dto.MockVehicleRcRegistryResponse;
import com.ordertracking.verification.service.MockVehicleRcRegistryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/verifications/mock-registry/vehicle-rc")
@RequiredArgsConstructor
public class MockVehicleRcRegistryController {

    private final MockVehicleRcRegistryService registryService;

    @PostMapping
    public ResponseEntity<MockVehicleRcRegistryResponse> addRecord(
            @Valid @RequestBody MockVehicleRcRegistryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registryService.addRecord(request));
    }
}