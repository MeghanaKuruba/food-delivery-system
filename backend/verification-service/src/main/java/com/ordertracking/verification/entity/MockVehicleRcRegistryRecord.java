package com.ordertracking.verification.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "mock_vehicle_rc_registry")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MockVehicleRcRegistryRecord {

    @Id
    @Column(name = "registration_number", nullable = false, length = 20)
    private String registrationNumber;

    @Column(nullable = false, length = 200)
    private String ownerName;

    @Column(length = 100)
    private String vehicleClass;

    @Column(length = 50)
    private String fuelType;

    @Column(length = 200)
    private String manufacturer;

    @Column(length = 200)
    private String model;

    @Column(nullable = false, length = 100)
    private String chassisNumber;

    @Column(nullable = false, length = 100)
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