package com.ordertracking.verification.service.impl;

import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.dto.VerificationResult;
import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


@Service
@RequiredArgsConstructor
@Slf4j
public class VerificationEngineImpl implements VerificationEngine {

    private final OcrService ocrService;

    private final PanVerificationDecisionService panVerificationDecisionService;

    private final GstVerificationDecisionService gstVerificationDecisionService;

    private final FssaiVerificationDecisionService fssaiVerificationDecisionService;

    private final VehicleRcVerificationDecisionService vehicleRcVerificationDecisionService;

    private final VehicleInsuranceVerificationDecisionService vehicleInsuranceVerificationDecisionService;

    private final DrivingLicenseVerificationDecisionService drivingLicenseVerificationDecisionService;

    @Override
    public VerificationResult verify(VerificationDocument document) {
        log.info(
                "Starting document verification. documentId={}, documentType={}",
                document.getDocumentId(),
                document.getDocumentType()
        );

        OcrResult ocrResult = ocrService.extractText(document);

        if (!ocrResult.successful()) {
            log.warn(
                    "OCR extraction unsuccessful. documentId={}, reason={}",
                    document.getDocumentId(),
                    ocrResult.reason()
            );

            return new VerificationResult(
                    DocumentStatus.MANUAL_REVIEW,
                    ocrResult.reason(),
                    ocrResult.extractedData()
            );
        }

        if (document.getDocumentType() == DocumentType.PAN) {
            return panVerificationDecisionService.decide(ocrResult);
        }

        if (document.getDocumentType() == DocumentType.GST) {
            return gstVerificationDecisionService.decide(ocrResult);
        }

        if (document.getDocumentType() == DocumentType.FSSAI) {
            return fssaiVerificationDecisionService.decide(ocrResult);
        }

        if (document.getDocumentType() == DocumentType.VEHICLE_INSURANCE) {
            return vehicleInsuranceVerificationDecisionService.decide(ocrResult);
        }

        if (document.getDocumentType() == DocumentType.VEHICLE_RC) {
            return vehicleRcVerificationDecisionService.decide(ocrResult);
        }

        if (document.getDocumentType() == DocumentType.DRIVING_LICENSE) {
            return drivingLicenseVerificationDecisionService.decide(ocrResult);
        }

        log.info(
                "OCR text extracted successfully. documentId={}, characterCount={}",
                document.getDocumentId(),
                ocrResult.extractedText().length()
        );

        return new VerificationResult(
                DocumentStatus.MANUAL_REVIEW,
                "Document text extracted successfully. Document verification rules are pending.",
                ocrResult.extractedData()
        );
    }

}