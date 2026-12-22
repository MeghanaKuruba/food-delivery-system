package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.MockVehicleInsuranceRegistryRequest;
import com.ordertracking.verification.dto.MockVehicleInsuranceRegistryResponse;
import com.ordertracking.verification.entity.MockVehicleInsuranceRegistryRecord;
import com.ordertracking.verification.exception.DuplicateVehicleInsuranceRegistryRecordException;
import com.ordertracking.verification.repository.MockVehicleInsuranceRegistryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MockVehicleInsuranceRegistryService {

    private final MockVehicleInsuranceRegistryRepository repository;

    @Transactional
    public MockVehicleInsuranceRegistryResponse addRecord(
            MockVehicleInsuranceRegistryRequest request
    ) {
        String policyNumber = normalize(request.getPolicyNumber());

        if (repository.existsById(policyNumber)) {
            throw new DuplicateVehicleInsuranceRegistryRecordException(
                    "A mock insurance registry record already exists for this policy number."
            );
        }

        MockVehicleInsuranceRegistryRecord record =
                MockVehicleInsuranceRegistryRecord.builder()
                        .policyNumber(policyNumber)
                        .registrationNumber(normalize(request.getRegistrationNumber()))
                        .ownerName(request.getOwnerName().trim())
                        .insuranceCompany(request.getInsuranceCompany().trim())
                        .insuranceValidUntil(request.getInsuranceValidUntil())
                        .vehicleModel(blankToNull(request.getVehicleModel()))
                        .fuelType(blankToNull(request.getFuelType()))
                        .chassisNumber(blankToNull(request.getChassisNumber()))
                        .engineNumber(blankToNull(request.getEngineNumber()))
                        .active(request.isActive())
                        .build();

        return toResponse(repository.save(record));
    }

    @Transactional(readOnly = true)
    public Optional<MockVehicleInsuranceRegistryRecord> findByPolicyNumber(
            String policyNumber
    ) {
        return repository.findById(normalize(policyNumber));
    }

    private String normalize(String value) {
        return value.trim().replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private MockVehicleInsuranceRegistryResponse toResponse(
            MockVehicleInsuranceRegistryRecord record
    ) {
        return new MockVehicleInsuranceRegistryResponse(
                record.getPolicyNumber(),
                record.getRegistrationNumber(),
                record.getOwnerName(),
                record.getInsuranceCompany(),
                record.getInsuranceValidUntil(),
                record.getVehicleModel(),
                record.getFuelType(),
                record.getChassisNumber(),
                record.getEngineNumber(),
                record.isActive(),
                "MOCK"
        );
    }
}