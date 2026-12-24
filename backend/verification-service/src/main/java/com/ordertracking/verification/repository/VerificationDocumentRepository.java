package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.VerificationDocument;
import com.ordertracking.verification.enums.DocumentStatus;
import com.ordertracking.verification.enums.DocumentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface VerificationDocumentRepository extends JpaRepository<VerificationDocument, String> {

    List<VerificationDocument> findByVerificationApplicationId(Long applicationId);

    boolean existsByVerificationApplicationIdAndDocumentType(Long applicationId, DocumentType documentType);

    /**
     * Manual review queue: documents waiting for a reviewer plus documents whose
     * background verification has been stuck in UNDER_REVIEW since before {@code stuckBefore}.
     * Oldest first, so the longest-waiting applicant is reviewed first.
     */
    @Query(
            value = """
                    select d from VerificationDocument d
                    join fetch d.verificationApplication
                    where (d.status = :manualReview
                           or (d.status = :underReview and d.statusChangedAt < :stuckBefore))
                      and (:documentType is null or d.documentType = :documentType)
                    order by d.statusChangedAt asc
                    """,
            countQuery = """
                    select count(d) from VerificationDocument d
                    where (d.status = :manualReview
                           or (d.status = :underReview and d.statusChangedAt < :stuckBefore))
                      and (:documentType is null or d.documentType = :documentType)
                    """
    )
    Page<VerificationDocument> findReviewQueue(
            @Param("manualReview") DocumentStatus manualReview,
            @Param("underReview") DocumentStatus underReview,
            @Param("stuckBefore") LocalDateTime stuckBefore,
            @Param("documentType") DocumentType documentType,
            Pageable pageable
    );
}
