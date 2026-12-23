package com.ordertracking.verification.service.impl;

import com.ordertracking.verification.dto.CreateVerificationApplicationRequest;
import com.ordertracking.verification.dto.VerificationApplicationResponse;
import com.ordertracking.verification.entity.VerificationApplication;
import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.event.ApplicationSubmittedEvent;
import com.ordertracking.verification.exception.VerificationApplicationNotFoundException;
import com.ordertracking.verification.mapper.VerificationMapper;
import com.ordertracking.verification.repository.VerificationApplicationRepository;
import com.ordertracking.verification.repository.VerificationDocumentRepository;
import com.ordertracking.verification.service.DocumentStatusTransitionService;
import com.ordertracking.verification.service.VerificationApplicationStatusService;
import com.ordertracking.verification.service.VerificationApplicationValidationService;
import com.ordertracking.verification.service.VerificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class VerificationServiceImpl implements VerificationService {

    private final VerificationApplicationRepository applicationRepository;

    private final VerificationMapper verificationMapper;

    private final VerificationApplicationValidationService verificationApplicationValidationService;

    private final VerificationDocumentRepository documentRepository;

    private final DocumentStatusTransitionService documentStatusTransitionService;

    private final VerificationApplicationStatusService applicationStatusService;

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public VerificationApplicationResponse createApplication(CreateVerificationApplicationRequest request) {

        log.info(
                "Creating verification application. authUserId={}, applicantType={}",
                request.getAuthUserId(),
                request.getApplicantType()
        );

        VerificationApplication application =
                VerificationApplication.builder()
                        .authUserId(request.getAuthUserId())
                        .applicantType(request.getApplicantType())
                        .referenceId(verificationMapper.generateReferenceId())
                        .build();

        VerificationApplication saved = applicationRepository.save(application);

        log.info(
                "Verification application created. id={}, authUserId={}, type={}, referenceId={}",
                saved.getId(),
                saved.getAuthUserId(),
                saved.getApplicantType(),
                saved.getReferenceId()
        );

        return verificationMapper.toVerificationAppResponse(saved);
    }

    @Override
    public VerificationApplicationResponse getApplication(Long applicationId) {

        log.debug(
                "Fetching verification application. applicationId={}",
                applicationId
        );

        VerificationApplication application =
                applicationRepository.findById(applicationId)
                        .orElseThrow(() -> {
                            log.warn(
                                    "Verification application not found. applicationId={}",
                                    applicationId
                            );

                            return new VerificationApplicationNotFoundException(
                                    "Verification application not found."
                            );
                        });

        return verificationMapper.toVerificationAppResponse(application);
    }

    @Override
    public List<VerificationApplicationResponse> getApplicationsByUser(Long authUserId) {

        log.debug(
                "Fetching verification applications. authUserId={}",
                authUserId
        );

        List<VerificationApplication> applications =
                applicationRepository.findByAuthUserId(authUserId);

        log.info(
                "Verification applications fetched. authUserId={}, count={}",
                authUserId,
                applications.size()
        );

        return applications
                .stream()
                .map(verificationMapper::toVerificationAppResponse)
                .toList();
    }

    @Override
    @Transactional
    public VerificationApplicationResponse submitApplication(Long applicationId) {

        log.info(
                "Submitting verification application. applicationId={}",
                applicationId
        );

        VerificationApplication application =
                applicationRepository.findById(applicationId)
                        .orElseThrow(() -> {

                            log.warn(
                                    "Verification application not found for submission. applicationId={}",
                                    applicationId
                            );

                            return new VerificationApplicationNotFoundException(
                                    "Verification application not found."
                            );
                        });

        verificationApplicationValidationService.validateRequiredDocuments(application);

        verificationApplicationValidationService.validateApplicationCanBeSubmitted(application);

        List<VerificationDocument> documentsToVerify =
                application.getDocuments()
                        .stream()
                        .filter(document -> document.getStatus() == DocumentStatus.UPLOADED)
                        .toList();

        documentsToVerify.forEach(document ->
                documentStatusTransitionService.transition(document, DocumentStatus.UNDER_REVIEW)
        );

        documentRepository.saveAll(documentsToVerify);

        VerificationApplication updated = applicationStatusService.refreshStatus(applicationId);

        List<String> documentIds = documentsToVerify.stream()
                .map(VerificationDocument::getDocumentId)
                .toList();

        /*
         * Verification itself runs in the background after this
         * transaction commits (see ApplicationSubmittedListener).
         */
        eventPublisher.publishEvent(new ApplicationSubmittedEvent(applicationId, documentIds));

        log.info(
                "Verification application submitted. Background verification scheduled. applicationId={}, status={}, documentIds={}",
                updated.getId(),
                updated.getStatus(),
                documentIds
        );

        return verificationMapper.toVerificationAppResponse(updated);
    }
}