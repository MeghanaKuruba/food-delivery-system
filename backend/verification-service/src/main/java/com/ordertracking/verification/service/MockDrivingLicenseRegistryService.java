package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.MockDrivingLicenseRegistryRequest;
import com.ordertracking.verification.dto.MockDrivingLicenseRegistryResponse;
import com.ordertracking.verification.entity.MockDrivingLicenseRegistryRecord;
import com.ordertracking.verification.exception.DuplicateDrivingLicenseRegistryRecordException;
import com.ordertracking.verification.repository.MockDrivingLicenseRegistryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MockDrivingLicenseRegistryService {

    private final MockDrivingLicenseRegistryRepository repository;

    @Transactional
    public MockDrivingLicenseRegistryResponse addRecord(
            MockDrivingLicenseRegistryRequest request
    ) {
        String dlNumber = normalizeIdentifier(request.getDlNumber());

        if (repository.existsById(dlNumber)) {
            throw new DuplicateDrivingLicenseRegistryRecordException(
                    "A mock driving licence registry record already exists for this licence number."
            );
        }

        MockDrivingLicenseRegistryRecord record =
                MockDrivingLicenseRegistryRecord.builder()
                        .dlNumber(dlNumber)
                        .name(request.getName().trim())
                        .dateOfBirth(request.getDateOfBirth())
                        .address(blankToNull(request.getAddress()))
                        .authorisationToDrive(blankToNull(request.getAuthorisationToDrive()))
                        .validFrom(request.getValidFrom())
                        .validTo(request.getValidTo())
                        .active(request.isActive())
                        .build();

        return toResponse(repository.save(record));
    }

    @Transactional(readOnly = true)
    public Optional<MockDrivingLicenseRegistryRecord> findByDlNumber(String dlNumber) {
        return repository.findById(normalizeIdentifier(dlNumber));
    }

    private String normalizeIdentifier(String value) {
        return value.trim()
                .replaceAll("[^a-zA-Z0-9]", "")
                .toUpperCase(Locale.ROOT);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private MockDrivingLicenseRegistryResponse toResponse(
            MockDrivingLicenseRegistryRecord record
    ) {
        return new MockDrivingLicenseRegistryResponse(
                record.getDlNumber(),
                record.getName(),
                record.getDateOfBirth(),
                record.getAddress(),
                record.getAuthorisationToDrive(),
                record.getValidFrom(),
                record.getValidTo(),
                record.isActive(),
                "MOCK"
        );
    }
}
