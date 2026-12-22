package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.MockVehicleRcRegistryRequest;
import com.ordertracking.verification.dto.MockVehicleRcRegistryResponse;
import com.ordertracking.verification.entity.MockVehicleRcRegistryRecord;
import com.ordertracking.verification.exception.DuplicateVehicleRcRegistryRecordException;
import com.ordertracking.verification.repository.MockVehicleRcRegistryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MockVehicleRcRegistryService {

    private final MockVehicleRcRegistryRepository repository;

    @Transactional
    public MockVehicleRcRegistryResponse addRecord(
            MockVehicleRcRegistryRequest request
    ) {
        String registrationNumber = normalizeIdentifier(
                request.getRegistrationNumber()
        );

        if (repository.existsById(registrationNumber)) {
            throw new DuplicateVehicleRcRegistryRecordException(
                    "A mock RC registry record already exists for this registration number."
            );
        }

        MockVehicleRcRegistryRecord record =
                MockVehicleRcRegistryRecord.builder()
                        .registrationNumber(registrationNumber)
                        .ownerName(request.getOwnerName().trim())
                        .vehicleClass(blankToNull(request.getVehicleClass()))
                        .fuelType(blankToNull(request.getFuelType()))
                        .manufacturer(blankToNull(request.getManufacturer()))
                        .model(blankToNull(request.getModel()))
                        .chassisNumber(normalizeIdentifier(request.getChassisNumber()))
                        .engineNumber(normalizeIdentifier(request.getEngineNumber()))
                        .active(request.isActive())
                        .build();

        return toResponse(repository.save(record));
    }

    @Transactional(readOnly = true)
    public Optional<MockVehicleRcRegistryRecord> findByRegistrationNumber(
            String registrationNumber
    ) {
        return repository.findById(normalizeIdentifier(registrationNumber));
    }

    private String normalizeIdentifier(String value) {
        return value.trim()
                .replaceAll("[^a-zA-Z0-9]", "")
                .toUpperCase(Locale.ROOT);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private MockVehicleRcRegistryResponse toResponse(
            MockVehicleRcRegistryRecord record
    ) {
        return new MockVehicleRcRegistryResponse(
                record.getRegistrationNumber(),
                record.getOwnerName(),
                record.getVehicleClass(),
                record.getFuelType(),
                record.getManufacturer(),
                record.getModel(),
                record.getChassisNumber(),
                record.getEngineNumber(),
                record.isActive(),
                "MOCK"
        );
    }
}