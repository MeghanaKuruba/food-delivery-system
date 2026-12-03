package com.ordertracking.verification.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "mock_fssai_registry")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MockFssaiRegistryRecord {

    @Id
    @Column(name = "license_number", nullable = false, length = 14)
    private String licenseNumber;

    @Column(nullable = false, length = 200)
    private String businessName;

    @Column(length = 1000)
    private String premisesAddress;

    @Column(length = 200)
    private String kindOfBusiness;

    @Column(length = 1000)
    private String licenseCategory;

    @Column(nullable = false)
    private LocalDate validUntil;

    @Column(nullable = false)
    private LocalDate issuedDate;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}