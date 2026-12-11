package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.MockVehicleRcRegistryRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MockVehicleRcRegistryRepository
        extends JpaRepository<MockVehicleRcRegistryRecord, String> {
}
