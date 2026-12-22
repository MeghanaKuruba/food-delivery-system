package com.ordertracking.verification.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "mock_driving_license_registry")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MockDrivingLicenseRegistryRecord {

    @Id
    @Column(name = "dl_number", nullable = false, length = 20)
    private String dlNumber;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false)
    private LocalDate dateOfBirth;

    @Column(length = 500)
    private String address;

    @Column(length = 200)
    private String authorisationToDrive;

    private LocalDate validFrom;

    @Column(nullable = false)
    private LocalDate validTo;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
