package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.MockPanRegistryRequest;
import com.ordertracking.verification.dto.MockPanRegistryResponse;
import com.ordertracking.verification.exception.DuplicatePanRegistryRecordException;
import com.ordertracking.verification.repository.MockPanRegistryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MockPanRegistryServiceTest {

    @Mock
    private MockPanRegistryRepository repository;

    @InjectMocks
    private MockPanRegistryService service;

    @Test
    void storesMockRegistryRecordAndAcceptsSlashDate() {
        MockPanRegistryRequest request = request();
        when(repository.existsById("AMNPG7909B")).thenReturn(false);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        MockPanRegistryResponse response = service.addRecord(request);

        assertEquals("AMNPG7909B", response.panNumber());
        assertEquals("PRAKHAR GUPTA", response.fullName());
        assertEquals(LocalDate.of(1994, 9, 14), response.dateOfBirth());
        assertEquals("MOCK", response.source());
        verify(repository).save(any());
    }

    @Test
    void rejectsDuplicatePanRegistryRecord() {
        when(repository.existsById("AMNPG7909B")).thenReturn(true);

        assertThrows(DuplicatePanRegistryRecordException.class, () -> service.addRecord(request()));
    }

    private MockPanRegistryRequest request() {
        MockPanRegistryRequest request = new MockPanRegistryRequest();
        request.setPanNumber("amnpg7909b");
        request.setFullName("PRAKHAR GUPTA");
        request.setFatherName("DINESH KUMAR GUPTA");
        request.setDateOfBirth("14/09/1994");
        return request;
    }
}
