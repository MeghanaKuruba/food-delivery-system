package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.MockDrivingLicenseRegistryRequest;
import com.ordertracking.verification.dto.MockDrivingLicenseRegistryResponse;
import com.ordertracking.verification.exception.DuplicateDrivingLicenseRegistryRecordException;
import com.ordertracking.verification.repository.MockDrivingLicenseRegistryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MockDrivingLicenseRegistryServiceTest {

    @Mock
    private MockDrivingLicenseRegistryRepository repository;

    @InjectMocks
    private MockDrivingLicenseRegistryService service;

    @Test
    void storesRegistryRecordAndNormalizesLicenceNumber() {
        when(repository.existsById("MH1220110012345")).thenReturn(false);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        MockDrivingLicenseRegistryResponse response = service.addRecord(request());

        assertEquals("MH1220110012345", response.dlNumber());
        assertEquals("RAVI KUMAR", response.name());
        assertEquals("MOCK", response.source());
    }

    @Test
    void rejectsDuplicateLicenceNumber() {
        when(repository.existsById("MH1220110012345")).thenReturn(true);

        assertThrows(DuplicateDrivingLicenseRegistryRecordException.class, () -> service.addRecord(request()));
    }

    private MockDrivingLicenseRegistryRequest request() {
        MockDrivingLicenseRegistryRequest request = new MockDrivingLicenseRegistryRequest();
        request.setDlNumber("mh12 20110012345");
        request.setName("RAVI KUMAR");
        request.setDateOfBirth(LocalDate.of(1990, 5, 18));
        request.setAuthorisationToDrive("MCWG, LMV");
        request.setValidTo(LocalDate.of(2031, 5, 17));
        return request;
    }
}
