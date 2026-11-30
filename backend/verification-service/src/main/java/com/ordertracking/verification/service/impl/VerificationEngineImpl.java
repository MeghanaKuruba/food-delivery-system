package com.ordertracking.verification.service.impl;

import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.dto.VerificationResult;
import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.service.OcrService;
import com.ordertracking.verification.service.VerificationEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class VerificationEngineImpl implements VerificationEngine {

    private static final Pattern PAN_NUMBER_PATTERN =
            Pattern.compile("^[A-Z]{5}[0-9]{4}[A-Z]$");

    private final OcrService ocrService;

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
            return verifyPan(ocrResult);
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

    private VerificationResult verifyPan(OcrResult ocrResult) {
        Object rawPanNumber = ocrResult.extractedData().get("panNumber");
        String panNumber = rawPanNumber == null
                ? ""
                : rawPanNumber.toString().trim().toUpperCase();

        if (!PAN_NUMBER_PATTERN.matcher(panNumber).matches()) {
            return new VerificationResult(
                    DocumentStatus.REUPLOAD_REQUIRED,
                    "PAN number is missing or does not match the expected format. Please upload a clearer PAN document.",
                    ocrResult.extractedData()
            );
        }

        return new VerificationResult(
                DocumentStatus.MANUAL_REVIEW,
                "PAN number format is valid. Applicant comparison and registry verification are pending.",
                ocrResult.extractedData()
        );
    }
}