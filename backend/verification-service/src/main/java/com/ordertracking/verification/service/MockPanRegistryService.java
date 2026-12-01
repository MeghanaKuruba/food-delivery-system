package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.MockPanRegistryRequest;
import com.ordertracking.verification.dto.MockPanRegistryResponse;
import com.ordertracking.verification.entity.MockPanRegistryRecord;
import com.ordertracking.verification.exception.DuplicatePanRegistryRecordException;
import com.ordertracking.verification.repository.MockPanRegistryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class MockPanRegistryService {

    private final MockPanRegistryRepository repository;

    @Transactional
    public MockPanRegistryResponse addRecord(MockPanRegistryRequest request) {
        String panNumber = request.getPanNumber().trim().toUpperCase(Locale.ROOT);
        if (repository.existsById(panNumber)) {
            throw new DuplicatePanRegistryRecordException(
                    "A mock registry record already exists for this PAN."
            );
        }

        MockPanRegistryRecord record = MockPanRegistryRecord.builder()
                .panNumber(panNumber)
                .fullName(request.getFullName().trim())
                .fatherName(request.getFatherName().trim())
                .dateOfBirth(PanIdentityNormalizer.parseDate(request.getDateOfBirth()))
                .build();

        return toResponse(repository.save(record));
    }

    @Transactional(readOnly = true)
    public java.util.Optional<MockPanRegistryRecord> findByPanNumber(String panNumber) {
        return repository.findById(panNumber.trim().toUpperCase(Locale.ROOT));
    }

    private MockPanRegistryResponse toResponse(MockPanRegistryRecord record) {
        return MockPanRegistryResponse.builder()
                .panNumber(record.getPanNumber())
                .fullName(record.getFullName())
                .fatherName(record.getFatherName())
                .dateOfBirth(record.getDateOfBirth())
                .source("MOCK")
                .build();
    }
}