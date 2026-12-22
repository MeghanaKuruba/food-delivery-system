package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.dto.VerificationResult;
import com.ordertracking.verification.entity.MockDrivingLicenseRegistryRecord;
import com.ordertracking.verification.enums.DocumentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DrivingLicenseVerificationDecisionServiceTest {

    private static final String DL_NUMBER = "MH1220110012345";
    private static final String NAME = "RAVI KUMAR";
    private static final LocalDate DOB = LocalDate.of(1990, 5, 18);
    private static final LocalDate VALID_FROM = LocalDate.of(2011, 6, 1);
    private static final LocalDate VALID_TO = LocalDate.now().plusYears(5);
    private static final DateTimeFormatter OCR_DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    @Mock
    private MockDrivingLicenseRegistryService registryService;

    @InjectMocks
    private DrivingLicenseVerificationDecisionService decisionService;

    @Test
    void verifiesWhenExtractedDetailsMatchActiveRegistryRecord() {
        when(registryService.findByDlNumber(DL_NUMBER)).thenReturn(Optional.of(registryRecord(true, VALID_TO)));

        VerificationResult result = decide(extracted());

        assertEquals(DocumentStatus.VERIFIED, result.status());
    }

    @Test
    void ignoresSeparatorsCaseAndVehicleClassOrder() {
        when(registryService.findByDlNumber(DL_NUMBER)).thenReturn(Optional.of(registryRecord(true, VALID_TO)));
        Map<String, Object> data = extracted();
        data.put("dlNumber", "mh-12 2011 0012345");
        data.put("name", "Ravi   Kumar");
        data.put("authorisationToDrive", "LMV / MCWG");

        VerificationResult result = decide(data);

        assertEquals(DocumentStatus.VERIFIED, result.status());
    }

    @Test
    void requestsReuploadForMalformedLicenceNumber() {
        Map<String, Object> data = extracted();
        data.put("dlNumber", "MH12-ABC");

        VerificationResult result = decide(data);

        assertEquals(DocumentStatus.REUPLOAD_REQUIRED, result.status());
        verify(registryService, never()).findByDlNumber(anyString());
    }

    @Test
    void requestsManualReviewWhenLicenceNumberIsMissing() {
        Map<String, Object> data = extracted();
        data.remove("dlNumber");

        assertEquals(DocumentStatus.MANUAL_REVIEW, decide(data).status());
    }

    @Test
    void requestsManualReviewWhenDateOfBirthIsMissing() {
        Map<String, Object> data = extracted();
        data.remove("dateOfBirth");

        assertEquals(DocumentStatus.MANUAL_REVIEW, decide(data).status());
    }

    @Test
    void marksExpiredWhenExtractedValidityIsInThePast() {
        Map<String, Object> data = extracted();
        data.put("validTo", LocalDate.now().minusDays(1).format(OCR_DATE));

        VerificationResult result = decide(data);

        assertEquals(DocumentStatus.EXPIRED, result.status());
        verify(registryService, never()).findByDlNumber(anyString());
    }

    @Test
    void requestsManualReviewWhenRegistryRecordIsMissing() {
        when(registryService.findByDlNumber(DL_NUMBER)).thenReturn(Optional.empty());

        assertEquals(DocumentStatus.MANUAL_REVIEW, decide(extracted()).status());
    }

    @Test
    void rejectsWhenRegistryRecordIsInactive() {
        when(registryService.findByDlNumber(DL_NUMBER)).thenReturn(Optional.of(registryRecord(false, VALID_TO)));

        assertEquals(DocumentStatus.REJECTED, decide(extracted()).status());
    }

    @Test
    void requestsManualReviewWhenNameDoesNotMatchRegistry() {
        when(registryService.findByDlNumber(DL_NUMBER)).thenReturn(Optional.of(registryRecord(true, VALID_TO)));
        Map<String, Object> data = extracted();
        data.put("name", "SOMEONE ELSE");

        assertEquals(DocumentStatus.MANUAL_REVIEW, decide(data).status());
    }

    @Test
    void requestsManualReviewWhenVehicleClassesDoNotMatchRegistry() {
        when(registryService.findByDlNumber(DL_NUMBER)).thenReturn(Optional.of(registryRecord(true, VALID_TO)));
        Map<String, Object> data = extracted();
        data.put("authorisationToDrive", "MCWG");

        assertEquals(DocumentStatus.MANUAL_REVIEW, decide(data).status());
    }

    @Test
    void verifiesWhenOptionalFieldsWereNotExtracted() {
        when(registryService.findByDlNumber(DL_NUMBER)).thenReturn(Optional.of(registryRecord(true, VALID_TO)));
        Map<String, Object> data = extracted();
        data.remove("validFrom");
        data.remove("authorisationToDrive");
        data.remove("address");

        assertEquals(DocumentStatus.VERIFIED, decide(data).status());
    }

    private VerificationResult decide(Map<String, Object> data) {
        return decisionService.decide(OcrResult.success("DL document", data));
    }

    private MockDrivingLicenseRegistryRecord registryRecord(boolean active, LocalDate validTo) {
        return MockDrivingLicenseRegistryRecord.builder()
                .dlNumber(DL_NUMBER)
                .name(NAME)
                .dateOfBirth(DOB)
                .address("Pune, Maharashtra")
                .authorisationToDrive("MCWG, LMV")
                .validFrom(VALID_FROM)
                .validTo(validTo)
                .active(active)
                .build();
    }

    private Map<String, Object> extracted() {
        Map<String, Object> data = new HashMap<>();
        data.put("dlNumber", "MH-1220110012345");
        data.put("name", NAME);
        data.put("dateOfBirth", DOB.format(OCR_DATE));
        data.put("address", "Flat 1, Some Street, Pune");
        data.put("authorisationToDrive", "MCWG LMV");
        data.put("validFrom", VALID_FROM.format(OCR_DATE));
        data.put("validTo", VALID_TO.format(OCR_DATE));
        return data;
    }
}
