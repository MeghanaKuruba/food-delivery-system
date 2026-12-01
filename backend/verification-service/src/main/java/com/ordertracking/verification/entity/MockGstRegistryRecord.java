package com.ordertracking.verification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "mock_gst_registry")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MockGstRegistryRecord {

    @Id
    @Column(name = "gst_number", nullable = false, length = 15)
    private String gstNumber;

    @Column(nullable = false, length = 200)
    private String legalName;

    @Column(length = 200)
    private String tradeName;

    @Column(length = 1000)
    private String businessAddress;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
