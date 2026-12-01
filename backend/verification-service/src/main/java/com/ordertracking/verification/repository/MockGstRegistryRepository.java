package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.MockGstRegistryRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MockGstRegistryRepository extends JpaRepository<MockGstRegistryRecord, String> {
}
