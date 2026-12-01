package com.ordertracking.verification.entity;

import com.ordertracking.verification.enums.DocumentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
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
@Table(name = "gst_verification_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GstVerificationRecord {

    @Id
    @Column(name = "document_id", nullable = false, length = 20)
    private String documentId;

    @OneToOne(optional = false)
    @MapsId
    @JoinColumn(name = "document_id", referencedColumnName = "document_id")
    private VerificationDocument verificationDocument;

    @Column(length = 15)
    private String extractedGstNumber;

    @Column(length = 200)
    private String extractedLegalName;

    @Column(length = 200)
    private String extractedTradeName;

    @Column(length = 1000)
    private String extractedBusinessAddress;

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
