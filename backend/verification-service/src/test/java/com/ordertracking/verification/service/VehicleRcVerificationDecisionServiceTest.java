package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.enums.DocumentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class VehicleRcVerificationDecisionServiceTest {

    @Mock
    private MockVehicleRcRegistryService registryService;

    @InjectMocks
    private VehicleRcVerificationDecisionService decisionService;

    @Test
    void requestsReuploadForMalformedRegistrationNumber() {
        Map<String, Object> data = Map.of(
                "registrationNumber", "MH12AB12",
                "ownerName", "RAVI KUMAR",
                "chassisNumber", "MA3EWDE1S00123456",
                "engineNumber", "K12MN1234567"
        );

        assertEquals(
                DocumentStatus.REUPLOAD_REQUIRED,
                decisionService.decide(OcrResult.success("RC document", data)).status()
        );
        verify(registryService, never()).findByRegistrationNumber(anyString());
    }
}
