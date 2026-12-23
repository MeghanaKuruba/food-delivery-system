package com.ordertracking.verification.service.impl;

import com.ordertracking.verification.dto.VerificationDocumentResponse;
import com.ordertracking.verification.entity.VerificationApplication;
import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.mapper.VerificationMapper;
import com.ordertracking.verification.repository.*;
import com.ordertracking.verification.service.VerificationApplicationStatusService;
import com.ordertracking.verification.service.storage.DocumentFileValidationService;
import com.ordertracking.verification.service.storage.DocumentStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReuploadDocumentTest {

    private static final String DOCUMENT_ID = "INS-12345678";

    @Mock
    private VerificationApplicationRepository applicationRepository;

    @Mock
    private VerificationDocumentRepository documentRepository;

    @Mock
    private PanVerificationRecordRepository panVerificationRecordRepository;

    @Mock
    private VehicleRcVerificationRecordRepository vehicleRcVerificationRecordRepository;

    @Mock
    private GstVerificationRecordRepository gstVerificationRecordRepository;

    @Mock
    private FssaiVerificationRecordRepository fssaiVerificationRecordRepository;

    @Mock
    private VerificationMapper verificationMapper;

    @Spy
    private DocumentStatusTransitionServiceImpl documentStatusTransitionService;

    @Mock
    private com.ordertracking.verification.service.VerificationApplicationValidationService validationService;

    @Mock
    private DocumentStorageService documentStorageService;

    @Mock
    private VehicleInsuranceVerificationRecordRepository vehicleInsuranceVerificationRecordRepository;

    @Mock
    private DrivingLicenseVerificationRecordRepository drivingLicenseVerificationRecordRepository;

    @Mock
    private DocumentFileValidationService documentFileValidationService;

    @Mock
    private VerificationApplicationStatusService applicationStatusService;

    @InjectMocks
    private VerificationDocumentServiceImpl documentService;

    private final MockMultipartFile newFile =
            new MockMultipartFile("document", "insurance.png", "image/png", new byte[]{1, 2, 3});

    @Test
    void expiredDocumentCanBeReuploadedAndWaitsForNextSubmit() {
        VerificationDocument document = document(DocumentStatus.EXPIRED);
        VerificationDocumentResponse response = VerificationDocumentResponse.builder()
                .documentId(DOCUMENT_ID)
                .status(DocumentStatus.UPLOADED)
                .build();

        when(documentRepository.findById(DOCUMENT_ID)).thenReturn(Optional.of(document));
        when(documentStorageService.store(newFile, DOCUMENT_ID, "VEHICLE_INSURANCE")).thenReturn("new-ref.png");
        when(documentRepository.save(document)).thenReturn(document);
        when(verificationMapper.toVerificationDocumentResponse(document)).thenReturn(response);

        documentService.updateDocument(DOCUMENT_ID, newFile);

        assertEquals(DocumentStatus.UPLOADED, document.getStatus());
        assertEquals("new-ref.png", document.getDocumentUrl());
        verify(vehicleInsuranceVerificationRecordRepository).deleteById(DOCUMENT_ID);
        verify(documentStorageService).delete("old-ref.png");
        verify(applicationStatusService).refreshStatus(3L);
    }

    @Test
    void rejectedDocumentCannotBeReuploaded() {
        when(documentRepository.findById(DOCUMENT_ID)).thenReturn(Optional.of(document(DocumentStatus.REJECTED)));

        assertThrows(IllegalStateException.class, () -> documentService.updateDocument(DOCUMENT_ID, newFile));

        verify(documentStorageService, never()).store(any(), anyString(), anyString());
    }

    private VerificationDocument document(DocumentStatus status) {
        return VerificationDocument.builder()
                .documentId(DOCUMENT_ID)
                .documentType(DocumentType.VEHICLE_INSURANCE)
                .documentUrl("old-ref.png")
                .status(status)
                .verificationApplication(VerificationApplication.builder().id(3L).build())
                .build();
    }
}
