package com.ordertracking.verification.service;

import com.ordertracking.verification.dto.DocumentFile;
import com.ordertracking.verification.dto.SubmitVerificationDocumentRequest;
import com.ordertracking.verification.dto.VerificationDocumentResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface VerificationDocumentService {

    VerificationDocumentResponse submitDocument(Long applicationId, SubmitVerificationDocumentRequest request);

    VerificationDocumentResponse getDocument(String documentId);

    List<VerificationDocumentResponse> getDocuments(Long applicationId);

    VerificationDocumentResponse updateDocument(String documentId, MultipartFile document);

    DocumentFile getDocumentFile(String documentId);
}