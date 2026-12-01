package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.MockGstRegistryRequest;
import com.ordertracking.verification.dto.MockGstRegistryResponse;
import com.ordertracking.verification.entity.MockGstRegistryRecord;
import com.ordertracking.verification.exception.DuplicateGstRegistryRecordException;
import com.ordertracking.verification.repository.MockGstRegistryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MockGstRegistryService {

    private final MockGstRegistryRepository repository;

    @Transactional
    public MockGstRegistryResponse addRecord(MockGstRegistryRequest request) {
        String gstNumber = normalizeGstNumber(request.getGstNumber());
        if (repository.existsById(gstNumber)) {
            throw new DuplicateGstRegistryRecordException(
                    "A mock GST registry record already exists for this GSTIN."
            );
        }

        MockGstRegistryRecord record = MockGstRegistryRecord.builder()
                .gstNumber(gstNumber)
                .legalName(request.getLegalName().trim())
                .tradeName(blankToNull(request.getTradeName()))
                .businessAddress(blankToNull(request.getBusinessAddress()))
                .build();
        return toResponse(repository.save(record));
    }

    @Transactional(readOnly = true)
    public Optional<MockGstRegistryRecord> findByGstNumber(String gstNumber) {
        return repository.findById(normalizeGstNumber(gstNumber));
    }

    private String normalizeGstNumber(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private MockGstRegistryResponse toResponse(MockGstRegistryRecord record) {
        return new MockGstRegistryResponse(
                record.getGstNumber(),
                record.getLegalName(),
                record.getTradeName(),
                record.getBusinessAddress(),
                "MOCK"
        );
    }
}
