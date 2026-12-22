package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.entity.MockVehicleInsuranceRegistryRecord;
import com.ordertracking.verification.enums.DocumentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehicleInsuranceVerificationDecisionServiceTest {

    private static final LocalDate VALID_UNTIL = LocalDate.now().plusYears(1);

    @Mock
    private MockVehicleInsuranceRegistryService registryService;

    @InjectMocks
    private VehicleInsuranceVerificationDecisionService decisionService;

    @Test
    void requestsReuploadForMalformedRegistrationNumber() {
        Map<String, Object> data = extracted();
        data.put("registrationNumber", "INVALID");

        assertEquals(
                DocumentStatus.REUPLOAD_REQUIRED,
                decisionService.decide(OcrResult.success("Insurance document", data)).status()
        );
        verify(registryService, never()).findByPolicyNumber(anyString());
    }

    @Test
    void matchesRegistrationNumberIgnoringDashes() {
        when(registryService.findByPolicyNumber("POL123456")).thenReturn(Optional.of(
                MockVehicleInsuranceRegistryRecord.builder()
                        .policyNumber("POL123456")
                        .registrationNumber("MH12AB1234")
                        .ownerName("RAVI KUMAR")
                        .insuranceCompany("ACME INSURANCE")
                        .insuranceValidUntil(VALID_UNTIL)
                        .active(true)
                        .build()
        ));

        assertEquals(
                DocumentStatus.VERIFIED,
                decisionService.decide(OcrResult.success("Insurance document", extracted())).status()
        );
    }

    private Map<String, Object> extracted() {
        Map<String, Object> data = new HashMap<>();
        data.put("policyNumber", "POL123456");
        data.put("registrationNumber", "MH-12-AB-1234");
        data.put("ownerName", "Ravi Kumar");
        data.put("insuranceCompany", "Acme Insurance");
        data.put("insuranceValidUntil", VALID_UNTIL.toString());
        return data;
    }
}
