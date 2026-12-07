package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.MockVehicleInsuranceRegistryRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MockVehicleInsuranceRegistryRepository
        extends JpaRepository<MockVehicleInsuranceRegistryRecord, String> {
}