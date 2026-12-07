package com.ordertracking.verification.entity;

import com.ordertracking.verification.enums.DocumentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "vehicle_insurance_verification_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehicleInsuranceVerificationRecord {

    @Id
    @Column(name = "document_id", nullable = false, length = 20)
    private String documentId;

    @OneToOne(optional = false)
    @MapsId
    @JoinColumn(name = "document_id", referencedColumnName = "document_id")
    private VerificationDocument verificationDocument;

    @Column(length = 100)
    private String extractedPolicyNumber;

    @Column(length = 20)
    private String extractedRegistrationNumber;

    @Column(length = 200)
    private String extractedOwnerName;

    @Column(length = 200)
    private String extractedInsuranceCompany;

    private LocalDate extractedInsuranceValidUntil;

    @Column(length = 200)
    private String extractedVehicleModel;

    @Column(length = 50)
    private String extractedFuelType;

    @Column(length = 100)
    private String extractedChassisNumber;

    @Column(length = 100)
    private String extractedEngineNumber;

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