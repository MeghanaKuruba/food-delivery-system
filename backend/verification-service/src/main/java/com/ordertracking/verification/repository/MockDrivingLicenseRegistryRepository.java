package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.MockDrivingLicenseRegistryRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MockDrivingLicenseRegistryRepository
        extends JpaRepository<MockDrivingLicenseRegistryRecord, String> {
}
