package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.MockFssaiRegistryRequest;
import com.ordertracking.verification.dto.MockFssaiRegistryResponse;
import com.ordertracking.verification.entity.MockFssaiRegistryRecord;
import com.ordertracking.verification.exception.DuplicateFssaiRegistryRecordException;
import com.ordertracking.verification.repository.MockFssaiRegistryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MockFssaiRegistryService {

    private final MockFssaiRegistryRepository repository;

    @Transactional
    public MockFssaiRegistryResponse addRecord(MockFssaiRegistryRequest request) {

        String licenseNumber = normalize(request.getLicenseNumber());

        if (repository.existsById(licenseNumber)) {
            throw new DuplicateFssaiRegistryRecordException(
                    "A mock FSSAI registry record already exists for this license number."
            );
        }

        MockFssaiRegistryRecord record = MockFssaiRegistryRecord.builder()
                .licenseNumber(licenseNumber)
                .businessName(request.getBusinessName().trim())
                .premisesAddress(blankToNull(request.getPremisesAddress()))
                .kindOfBusiness(blankToNull(request.getKindOfBusiness()))
                .licenseCategory(blankToNull(request.getLicenseCategory()))
                .issuedDate(request.getIssuedDate())
                .validUntil(request.getValidUntil())
                .active(request.isActive())
                .build();

        return toResponse(repository.save(record));
    }

    @Transactional(readOnly = true)
    public Optional<MockFssaiRegistryRecord> findByLicenseNumber(String licenseNumber) {
        return repository.findById(normalize(licenseNumber));
    }

    private String normalize(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private MockFssaiRegistryResponse toResponse(MockFssaiRegistryRecord record) {
        return new MockFssaiRegistryResponse(
                record.getLicenseNumber(),
                record.getBusinessName(),
                record.getPremisesAddress(),
                record.getKindOfBusiness(),
                record.getLicenseCategory(),
                record.getIssuedDate(),
                record.getValidUntil(),
                record.isActive(),
                "MOCK"
        );
    }
}