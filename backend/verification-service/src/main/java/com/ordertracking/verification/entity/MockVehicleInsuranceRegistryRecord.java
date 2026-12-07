package com.ordertracking.verification.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "mock_vehicle_insurance_registry")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MockVehicleInsuranceRegistryRecord {

    @Id
    @Column(name = "policy_number", nullable = false, length = 100)
    private String policyNumber;

    @Column(nullable = false, length = 20)
    private String registrationNumber;

    @Column(nullable = false, length = 200)
    private String ownerName;

    @Column(nullable = false, length = 200)
    private String insuranceCompany;

    @Column(nullable = false)
    private LocalDate insuranceValidUntil;

    @Column(length = 200)
    private String vehicleModel;

    @Column(length = 50)
    private String fuelType;

    @Column(length = 100)
    private String chassisNumber;

    @Column(length = 100)
    private String engineNumber;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}