package com.ordertracking.verification.controller;

import com.ordertracking.verification.dto.MockGstRegistryRequest;
import com.ordertracking.verification.dto.MockGstRegistryResponse;
import com.ordertracking.verification.service.MockGstRegistryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/verifications/mock-registry/gst")
@RequiredArgsConstructor
public class MockGstRegistryController {

    private final MockGstRegistryService mockGstRegistryService;

    @PostMapping
    public ResponseEntity<MockGstRegistryResponse> addRecord(
            @Valid @RequestBody MockGstRegistryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mockGstRegistryService.addRecord(request));
    }
}
