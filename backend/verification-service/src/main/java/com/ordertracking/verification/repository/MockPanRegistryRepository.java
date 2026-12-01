package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.MockPanRegistryRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MockPanRegistryRepository extends JpaRepository<MockPanRegistryRecord, String> {
}