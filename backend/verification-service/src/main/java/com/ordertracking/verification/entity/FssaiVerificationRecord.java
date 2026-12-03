package com.ordertracking.verification.entity;

import com.ordertracking.verification.enums.DocumentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "fssai_verification_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FssaiVerificationRecord {

    @Id
    @Column(name = "document_id", nullable = false, length = 20)
    private String documentId;

    @OneToOne(optional = false)
    @MapsId
    @JoinColumn(name = "document_id", referencedColumnName = "document_id")
    private VerificationDocument verificationDocument;

    @Column(length = 14)
    private String extractedLicenseNumber;

    @Column(length = 200)
    private String extractedBusinessName;

    @Column(length = 1000)
    private String extractedPremisesAddress;

    @Column(length = 200)
    private String extractedKindOfBusiness;

    @Column(length = 100)
    private String extractedLicenseCategory;

    private LocalDate extractedIssuedDate;

    private LocalDate extractedValidUntil;

    @Column(nullable = false)
    private boolean registryMatched;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DocumentStatus decision;

    @Column(length = 500)
    private String decisionReason;

    @Column(nullable = false)
    private LocalDateTime checkedAt;
}