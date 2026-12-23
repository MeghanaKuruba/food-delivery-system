package com.ordertracking.verification.event;

import com.ordertracking.verification.config.AsyncConfig;
import com.ordertracking.verification.service.VerificationDocumentVerificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class ApplicationSubmittedListener {

    private final VerificationDocumentVerificationService verificationDocumentVerificationService;

    /*
     * Runs only after the submit transaction has committed (so the
     * UNDER_REVIEW statuses are visible) and on a background thread
     * (so the submit API responds immediately).
     */
    @Async(AsyncConfig.DOCUMENT_VERIFICATION_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onApplicationSubmitted(ApplicationSubmittedEvent event) {

        log.info(
                "Starting background document verification. applicationId={}, documentCount={}",
                event.applicationId(),
                event.documentIds().size()
        );

        for (String documentId : event.documentIds()) {
            try {
                verificationDocumentVerificationService.verifyDocument(documentId);
            } catch (RuntimeException exception) {
                /*
                 * One failing document must not stop the others. It stays
                 * UNDER_REVIEW and can be retried with the manual verify endpoint.
                 */
                log.error(
                        "Background document verification failed. applicationId={}, documentId={}",
                        event.applicationId(),
                        documentId,
                        exception
                );
            }
        }

        log.info(
                "Background document verification finished. applicationId={}",
                event.applicationId()
        );
    }
}
