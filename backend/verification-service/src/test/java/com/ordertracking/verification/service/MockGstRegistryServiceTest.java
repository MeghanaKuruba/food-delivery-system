package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.MockGstRegistryRequest;
import com.ordertracking.verification.dto.MockGstRegistryResponse;
import com.ordertracking.verification.exception.DuplicateGstRegistryRecordException;
import com.ordertracking.verification.repository.MockGstRegistryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MockGstRegistryServiceTest {

    @Mock
    private MockGstRegistryRepository repository;

    @InjectMocks
    private MockGstRegistryService service;

    @Test
    void storesRegistryRecordAndNormalizesGstin() {
        when(repository.existsById("27AAPFU0939F1ZV")).thenReturn(false);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        MockGstRegistryResponse response = service.addRecord(request());

        assertEquals("27AAPFU0939F1ZV", response.gstNumber());
        assertEquals("ACME FOODS PRIVATE LIMITED", response.legalName());
        assertEquals("MOCK", response.source());
    }

    @Test
    void rejectsDuplicateGstin() {
        when(repository.existsById("27AAPFU0939F1ZV")).thenReturn(true);

        assertThrows(DuplicateGstRegistryRecordException.class, () -> service.addRecord(request()));
    }

    private MockGstRegistryRequest request() {
        MockGstRegistryRequest request = new MockGstRegistryRequest();
        request.setGstNumber("27aapfu0939f1zv");
        request.setLegalName("ACME FOODS PRIVATE LIMITED");
        request.setTradeName("ACME FOODS");
        request.setBusinessAddress("Mumbai");
        return request;
    }
}
