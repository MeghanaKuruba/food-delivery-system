package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.MockFssaiRegistryRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MockFssaiRegistryRepository
        extends JpaRepository<MockFssaiRegistryRecord, String> {
}