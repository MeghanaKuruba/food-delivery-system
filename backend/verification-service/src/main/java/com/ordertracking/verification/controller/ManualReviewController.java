package com.ordertracking.verification.controller;

import com.ordertracking.verification.dto.PageResponse;
import com.ordertracking.verification.dto.ReviewDetailsResponse;
import com.ordertracking.verification.dto.ReviewQueueItemResponse;
import com.ordertracking.verification.enums.DocumentType;
import com.ordertracking.verification.service.ManualReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Reviewer (KYC operations) endpoints used by the review console (static/review.html).
 *
 * TODO(security): restrict to ADMIN via JWT once the API gateway / JWT validation exists.
 */
@RestController
@RequestMapping("/verifications/admin")
@RequiredArgsConstructor
@Tag(name = "Manual Review (Admin)", description = "Review queue and review details for KYC reviewers")
public class ManualReviewController {

    private final ManualReviewService manualReviewService;

    @Operation(
            summary = "Manual review queue",
            description = "Documents in MANUAL_REVIEW plus documents stuck in UNDER_REVIEW, oldest first."
    )
    @GetMapping("/review-queue")
    public ResponseEntity<PageResponse<ReviewQueueItemResponse>> getReviewQueue(
            @RequestParam(required = false) DocumentType documentType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(manualReviewService.getReviewQueue(documentType, page, size));
    }

    @Operation(
            summary = "Review details for one document",
            description = "Document with OCR-extracted data, file URL, mock registry record and field-by-field comparison."
    )
    @GetMapping("/documents/{documentId}/review-details")
    public ResponseEntity<ReviewDetailsResponse> getReviewDetails(@PathVariable String documentId) {

        return ResponseEntity.ok(manualReviewService.getReviewDetails(documentId));
    }
}
