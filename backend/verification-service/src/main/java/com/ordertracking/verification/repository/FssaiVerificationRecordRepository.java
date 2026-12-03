package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.FssaiVerificationRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FssaiVerificationRecordRepository
        extends JpaRepository<FssaiVerificationRecord, String> {
}