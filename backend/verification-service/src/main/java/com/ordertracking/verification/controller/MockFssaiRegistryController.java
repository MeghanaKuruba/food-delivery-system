package com.ordertracking.verification.controller;

import com.ordertracking.verification.dto.MockFssaiRegistryRequest;
import com.ordertracking.verification.dto.MockFssaiRegistryResponse;
import com.ordertracking.verification.service.MockFssaiRegistryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/verifications/mock-registry/fssai")
@RequiredArgsConstructor
public class MockFssaiRegistryController {

    private final MockFssaiRegistryService mockFssaiRegistryService;

    @PostMapping
    public ResponseEntity<MockFssaiRegistryResponse> addRecord(
            @Valid @RequestBody MockFssaiRegistryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mockFssaiRegistryService.addRecord(request));
    }
}