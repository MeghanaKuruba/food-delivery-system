package com.ordertracking.verification.entity;

import com.ordertracking.verification.enums.DocumentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "pan_verification_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PanVerificationRecord {

    @jakarta.persistence.Id
    @Column(name = "document_id", nullable = false, length = 20)
    private String documentId;

    @OneToOne(optional = false)
    @MapsId
    @JoinColumn(name = "document_id", referencedColumnName = "document_id")
    private VerificationDocument verificationDocument;

    @Column(length = 10)
    private String extractedPanNumber;

    @Column(length = 150)
    private String extractedName;

    @Column(length = 150)
    private String extractedFatherName;

    @Column(length = 20)
    private String extractedDateOfBirth;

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