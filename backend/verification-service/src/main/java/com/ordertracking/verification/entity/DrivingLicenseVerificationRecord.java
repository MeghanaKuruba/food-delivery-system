package com.ordertracking.verification.entity;

import com.ordertracking.verification.enums.DocumentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "driving_license_verification_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DrivingLicenseVerificationRecord {

    @Id
    @Column(name = "document_id", nullable = false, length = 20)
    private String documentId;

    @OneToOne(optional = false)
    @MapsId
    @JoinColumn(name = "document_id", referencedColumnName = "document_id")
    private VerificationDocument verificationDocument;

    @Column(length = 20)
    private String extractedDlNumber;

    @Column(length = 200)
    private String extractedName;

    private LocalDate extractedDateOfBirth;

    @Column(length = 500)
    private String extractedAddress;

    @Column(length = 200)
    private String extractedAuthorisationToDrive;

    private LocalDate extractedValidFrom;

    private LocalDate extractedValidTo;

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
