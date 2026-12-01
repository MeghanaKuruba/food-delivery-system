package com.ordertracking.verification.controller;

import com.ordertracking.verification.dto.MockPanRegistryRequest;
import com.ordertracking.verification.dto.MockPanRegistryResponse;
import com.ordertracking.verification.service.MockPanRegistryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/verifications/mock-registry/pan")
@RequiredArgsConstructor
public class MockPanRegistryController {

    private final MockPanRegistryService mockPanRegistryService;

    @PostMapping
    public ResponseEntity<MockPanRegistryResponse> addRecord(
            @Valid @RequestBody MockPanRegistryRequest request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(mockPanRegistryService.addRecord(request));
    }
}